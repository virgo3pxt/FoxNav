package com.example.foxnav2;

import static org.junit.Assert.*;

import android.content.Intent;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Robolectric tests for MainActivity.
 * Run the Android Activity lifecycle on the JVM — no device/emulator needed.
 *
 * Coverage:
 * - Views initialized after onCreate
 * - "Start Assist" sets the ACTIVE alert banner
 * - "Stop" disables assist and resets UI
 * - "Where To Go" launches MapActivity
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class MainActivityRobolectricTest {

    @Test
    public void onCreate_statusViewInitialized() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                TextView tvStatus = activity.findViewById(R.id.tvStatus);
                assertNotNull("tvStatus must not be null", tvStatus);
            });
        }
    }

    @Test
    public void onCreate_distanceViewInitialized() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                TextView tvDistance = activity.findViewById(R.id.tvDistance);
                assertNotNull("tvDistance must not be null", tvDistance);
            });
        }
    }

    @Test
    public void onCreate_alertStateViewInitialized() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                TextView tvAlertState = activity.findViewById(R.id.tvAlertState);
                assertNotNull("tvAlertState must not be null", tvAlertState);
            });
        }
    }

    @Test
    public void btnStartAssist_setsActiveState() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnStartAssist).performClick();
                TextView tvAlertState = activity.findViewById(R.id.tvAlertState);
                assertEquals("Alert: ACTIVE", tvAlertState.getText().toString());
            });
        }
    }

    @Test
    public void btnStop_setsDisabledState() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                // Start assist first, then stop
                activity.findViewById(R.id.btnStartAssist).performClick();
                activity.findViewById(R.id.btnStop).performClick();
                TextView tvAlertState = activity.findViewById(R.id.tvAlertState);
                assertEquals("Alert: DISABLED", tvAlertState.getText().toString());
            });
        }
    }

    @Test
    public void btnStop_resetsDistanceText() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnStop).performClick();
                TextView tvDistance = activity.findViewById(R.id.tvDistance);
                assertEquals("-- m", tvDistance.getText().toString());
            });
        }
    }

    @Test
    public void btnDestination_launchesMapActivity() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnDestination).performClick();
                // Robolectric captures the started intent via ShadowActivity
                Intent started = org.robolectric.shadows.ShadowApplication
                        .getInstance()
                        .getNextStartedActivity();
                assertNotNull("An Intent should have been started", started);
                assertEquals(
                        MapActivity.class.getName(),
                        started.getComponent().getClassName());
            });
        }
    }
}
