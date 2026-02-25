package com.example.foxnav2;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso instrumented UI tests for MainActivity.
 * Requires a connected device or running emulator.
 *
 * Run with: ./gradlew connectedAndroidTest
 *
 * Note: BLE connection and location-dependent flows are NOT tested here
 * (hardware access). These tests cover the pure UI layer only.
 */
@LargeTest
@RunWith(AndroidJUnit4.class)
public class MainActivityEspressoTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule = new ActivityScenarioRule<>(MainActivity.class);

    // ---- Layout / Visibility -------------------------------------------

    @Test
    public void connectButton_isDisplayed() {
        onView(withId(R.id.btnConnect)).check(matches(isDisplayed()));
    }

    @Test
    public void startAssistButton_isDisplayed() {
        onView(withId(R.id.btnStartAssist)).check(matches(isDisplayed()));
    }

    @Test
    public void stopButton_isDisplayed() {
        onView(withId(R.id.btnStop)).check(matches(isDisplayed()));
    }

    @Test
    public void emergencyButton_isDisplayed() {
        onView(withId(R.id.btnEmergency)).check(matches(isDisplayed()));
    }

    @Test
    public void destinationButton_isDisplayed() {
        onView(withId(R.id.btnDestination)).check(matches(isDisplayed()));
    }

    @Test
    public void allButtonsClickable() {
        onView(withId(R.id.btnConnect)).check(matches(isClickable()));
        onView(withId(R.id.btnStartAssist)).check(matches(isClickable()));
        onView(withId(R.id.btnStop)).check(matches(isClickable()));
        onView(withId(R.id.btnEmergency)).check(matches(isClickable()));
        onView(withId(R.id.btnDestination)).check(matches(isClickable()));
    }

    // ---- UI State transitions ------------------------------------------

    @Test
    public void startAssist_showsActiveAlertState() {
        onView(withId(R.id.btnStartAssist)).perform(click());
        onView(withId(R.id.tvAlertState)).check(matches(withText("Alert: ACTIVE")));
    }

    @Test
    public void stop_showsDisabledAlertState() {
        onView(withId(R.id.btnStartAssist)).perform(click());
        onView(withId(R.id.btnStop)).perform(click());
        onView(withId(R.id.tvAlertState)).check(matches(withText("Alert: DISABLED")));
    }

    @Test
    public void stop_resetsDistanceDisplay() {
        onView(withId(R.id.btnStop)).perform(click());
        onView(withId(R.id.tvDistance)).check(matches(withText("-- m")));
    }

    @Test
    public void stop_resetsStatus_toDisconnected() {
        onView(withId(R.id.btnStop)).perform(click());
        onView(withId(R.id.tvStatus)).check(matches(withText("Status: Disconnected")));
    }

    // ---- Navigation ----------------------------------------------------

    @Test
    public void destinationButton_opensMapActivity() {
        // Verify MapActivity is launched (mapView should become visible)
        onView(withId(R.id.btnDestination)).perform(click());
        onView(withId(R.id.mapView)).check(matches(isDisplayed()));
    }
}
