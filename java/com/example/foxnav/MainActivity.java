package com.example.foxnav;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * FoxNav - Main screen focused on BLE obstacle detection.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FoxNav";

    // ====== BLE CONFIGURATION ======
    private static final String TARGET_DEVICE_NAME = "FOX_TOF";
    private static final UUID SERVICE_UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb");
    private static final UUID CHAR_UUID    = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");
    private static final UUID CCCD_UUID    = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    // ====== THRESHOLDS & HYSTERESIS (Meters) ======
    private static final double DIST_3M = 3.0;
    private static final double DIST_2M = 2.0;
    private static final double DIST_1M = 1.0;
    private static final double HYSTERESIS_RESET = 3.2;

    private boolean alert3mTriggered = false;
    private boolean alert2mTriggered = false;
    private boolean alert1mTriggered = false;

    private TextView tvStatus, tvDistance, tvAlertState;
    private BluetoothAdapter btAdapter;
    private BluetoothLeScanner bleScanner;
    private BluetoothGatt gatt;
    private TextToSpeech tts;
    private Vibrator vibrator;

    private boolean isScanning = false;
    private boolean assistEnabled = false;
    private boolean isTtsReady = false;

    private FusedLocationProviderClient fusedLocationClient;

    private final ActivityResultLauncher<String[]> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (Boolean.TRUE.equals(result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false))) {
                    Log.d(TAG, "Location permission granted");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvDistance = findViewById(R.id.tvDistance);
        tvAlertState = findViewById(R.id.tvAlertState);
        Button btnConnect = findViewById(R.id.btnConnect);
        Button btnStartAssist = findViewById(R.id.btnStartAssist);
        Button btnStop = findViewById(R.id.btnStop);
        Button btnEmergency = findViewById(R.id.btnEmergency);
        Button btnDestination = findViewById(R.id.btnDestination);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        initTTS();
        initBluetooth();

        btnConnect.setOnClickListener(v -> checkPermissionsAndScan());
        btnStartAssist.setOnClickListener(v -> {
            assistEnabled = true;
            speak("Obstacle assistance activated.");
            tvAlertState.setText("Alert: ACTIVE");
        });
        
        btnEmergency.setOnClickListener(v -> handleEmergency());
        
        btnDestination.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MapActivity.class);
            startActivity(intent);
        });

        btnStop.setOnClickListener(v -> stopEverything());
    }

    private void initTTS() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                isTtsReady = true;
            }
        });
    }

    private void initBluetooth() {
        BluetoothManager manager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (manager != null) {
            btAdapter = manager.getAdapter();
        }
    }

    private void checkPermissionsAndScan() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions = new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.RECORD_AUDIO
            };
        } else {
            permissions = new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.RECORD_AUDIO
            };
        }
        
        if (hasPermissions(permissions)) {
            startBleScan();
        } else {
            permLauncher.launch(permissions);
        }
    }

    private boolean hasPermissions(String[] permissions) {
        for (String p : permissions) {
            if (ActivityCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    @SuppressLint("MissingPermission")
    private void startBleScan() {
        if (isScanning || btAdapter == null || !btAdapter.isEnabled()) return;
        bleScanner = btAdapter.getBluetoothLeScanner();
        if (bleScanner == null) return;

        tvStatus.setText("Status: Searching...");
        isScanning = true;
        bleScanner.startScan(scanCallback);
        new Handler(Looper.getMainLooper()).postDelayed(this::stopBleScan, 15000);
    }

    @SuppressLint("MissingPermission")
    private void stopBleScan() {
        if (!isScanning || bleScanner == null) return;
        bleScanner.stopScan(scanCallback);
        isScanning = false;
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        @SuppressLint("MissingPermission")
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            if (TARGET_DEVICE_NAME.equals(device.getName())) {
                stopBleScan();
                tvStatus.setText("Status: Connecting...");
                gatt = device.connectGatt(MainActivity.this, false, gattCallback);
            }
        }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        @SuppressLint("MissingPermission")
        public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                runOnUiThread(() -> tvStatus.setText("Status: Connected"));
                g.discoverServices();
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                runOnUiThread(() -> tvStatus.setText("Status: Disconnected"));
                gatt = null;
            }
        }

        @Override
        @SuppressLint("MissingPermission")
        public void onServicesDiscovered(BluetoothGatt g, int status) {
            BluetoothGattService service = g.getService(SERVICE_UUID);
            if (service != null) {
                BluetoothGattCharacteristic characteristic = service.getCharacteristic(CHAR_UUID);
                if (characteristic != null) {
                    g.setCharacteristicNotification(characteristic, true);
                    BluetoothGattDescriptor descriptor = characteristic.getDescriptor(CCCD_UUID);
                    if (descriptor != null) {
                        descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                        g.writeDescriptor(descriptor);
                    }
                }
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            byte[] value = c.getValue();
            if (value == null) return;
            String msg = new String(value, StandardCharsets.UTF_8).trim();
            if (msg.startsWith("DIST:")) {
                try {
                    double distance = Double.parseDouble(msg.substring(5));
                    runOnUiThread(() -> {
                        tvDistance.setText(String.format(Locale.US, "%.2f m", distance));
                        if (assistEnabled) applyAlertLogic(distance);
                    });
                } catch (NumberFormatException ignored) {}
            }
        }
    };

    private void applyAlertLogic(double d) {
        if (d > HYSTERESIS_RESET) {
            alert3mTriggered = false; alert2mTriggered = false; alert1mTriggered = false;
            tvAlertState.setText("Alert: NONE");
            return;
        }
        if (d <= DIST_1M && !alert1mTriggered) {
            triggerAlert("Obstacle at one meter. Stop.", 1000, "Alert: 1m (STOP)");
            alert1mTriggered = true; alert2mTriggered = true; alert3mTriggered = true;
        } else if (d <= DIST_2M && !alert2mTriggered) {
            triggerAlert("Obstacle at two meters.", 500, "Alert: 2m");
            alert2mTriggered = true; alert3mTriggered = true;
        } else if (d <= DIST_3M && !alert3mTriggered) {
            triggerAlert("Obstacle at three meters.", 200, "Alert: 3m");
            alert3mTriggered = true;
        }
    }

    private void triggerAlert(String text, int vibeMs, String uiState) {
        speak(text);
        vibrate(vibeMs);
        tvAlertState.setText(uiState);
    }

    private void vibrate(int ms) {
        if (vibrator != null) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    private void speak(String text) {
        if (isTtsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "FoxNav");
        }
    }

    @SuppressLint("MissingPermission")
    private void handleEmergency() {
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                try {
                    List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    String addressStr = (addresses != null && !addresses.isEmpty()) ? addresses.get(0).getAddressLine(0) : "Unknown Address";
                    String msg = "Emergency! My current location is: " + addressStr;
                    speak(msg);
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                } catch (IOException e) {
                    Log.e(TAG, "Geocoder error", e);
                }
            } else {
                speak("Unable to get current location.");
            }
        });
    }

    private void stopEverything() {
        assistEnabled = false;
        tvAlertState.setText("Alert: DISABLED");
        tvDistance.setText("-- m");
        if (tts != null) tts.stop();
        if (gatt != null) {
            gatt.disconnect();
            gatt.close();
            gatt = null;
        }
        tvStatus.setText("Status: Disconnected");
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (tts != null) tts.shutdown();
    }
}
