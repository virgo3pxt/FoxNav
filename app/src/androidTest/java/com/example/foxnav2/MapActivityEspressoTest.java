package com.example.foxnav2;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;

import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso instrumented UI tests for MapActivity.
 * Requires a connected device or running emulator.
 *
 * Run with: ./gradlew connectedAndroidTest
 *
 * Note: Google Maps and voice recognition require real device capabilities.
 * These tests cover screen rendering and navigation only.
 */
@LargeTest
@RunWith(AndroidJUnit4.class)
public class MapActivityEspressoTest {

    @Rule
    public ActivityScenarioRule<MapActivity> activityRule = new ActivityScenarioRule<>(
            new Intent(ApplicationProvider.getApplicationContext(), MapActivity.class));

    // ---- Layout / Visibility -------------------------------------------

    @Test
    public void mapView_isDisplayed() {
        onView(withId(R.id.mapView)).check(matches(isDisplayed()));
    }

    @Test
    public void backButton_isDisplayed() {
        onView(withId(R.id.btnBack)).check(matches(isDisplayed()));
    }

    @Test
    public void backButton_isClickable() {
        onView(withId(R.id.btnBack)).check(matches(isClickable()));
    }

    // ---- Navigation ----------------------------------------------------

    @Test
    public void backButton_finishesActivity() {
        onView(withId(R.id.btnBack)).perform(click());
        // After finish(), MapActivity should no longer be in resumed state.
        // Espresso will return to the previous activity in the back stack.
        // We verify MapActivity's mapView is gone from the screen.
        onView(withId(R.id.mapView)).check(
                (view, noViewFoundException) -> {
                    // Either the view is not displayed or it doesn't exist — both are valid after
                    // finish()
                    if (view != null) {
                        org.hamcrest.MatcherAssert.assertThat(
                                view,
                                org.hamcrest.Matchers.not(isDisplayed()));
                    }
                });
    }
}
