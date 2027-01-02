/****************************************************************************
Copyright (c) 2015 Chukong Technologies Inc.
 
http://www.cocos2d-x.org

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
****************************************************************************/
package org.cocos2dx.cpp;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import org.cocos2dx.lib.Cocos2dxActivity;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import ai.elimu.analytics.utils.AssessmentEventUtil;
import ai.elimu.analytics.utils.LearningEventUtil;
import ai.elimu.model.v2.enums.content.NumeracySkill;
import ai.elimu.nya.BuildConfig;

public class AppActivity extends Cocos2dxActivity {

    private static final String TAG = "AppActivity";

    // Languages to say numbers in. Other device languages get English.
    private static final List<String> SPEECH_LANGUAGES = Arrays.asList("hi", "tl", "fil", "th", "vi");

    private static TextToSpeech textToSpeech;
    private static boolean isTextToSpeechReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        textToSpeech = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) {
                    Log.w(TAG, "TextToSpeech initialization failed: " + status);
                    return;
                }
                String language = Locale.getDefault().getLanguage();
                Locale locale = SPEECH_LANGUAGES.contains(language)
                        ? new Locale(language) : Locale.ENGLISH;
                int result = textToSpeech.setLanguage(locale);
                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "TextToSpeech language not available: " + locale);
                    return;
                }
                isTextToSpeechReady = true;
            }
        });
    }

    @Override
    protected void onDestroy() {
        isTextToSpeechReady = false;
        textToSpeech.shutdown();
        super.onDestroy();
    }

    /**
     * Called from native code (Speech.h) to say a number out loud.
     */
    public static void speakNumber(final int number) {
        // Native code runs on the GL thread, while TextToSpeech is managed on the UI thread
        ((Activity) getContext()).runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isTextToSpeechReady) {
                    textToSpeech.speak(String.valueOf(number), TextToSpeech.QUEUE_FLUSH, null,
                            "number_" + number);
                }
            }
        });
    }

    /**
     * Called from native code (NumberDisplay.cpp) when a number is presented to the learner.
     */
    public static void reportNumeracyLearningEvent(final int number) {
        final Context context = getContext();
        // Native code runs on the GL thread, while the library may show a Toast
        ((Activity) context).runOnUiThread(new Runnable() {
            @Override
            public void run() {
                JSONObject additionalData = new JSONObject();
                try {
                    additionalData.put("number_values", new JSONArray().put(number));
                } catch (JSONException e) {
                    throw new IllegalStateException(e);
                }
                LearningEventUtil.INSTANCE.reportNumeracyLearningEvent(
                        NumeracySkill.ONE_TO_ONE_CORRESPONDENCE,
                        additionalData,
                        context.getApplicationContext(),
                        BuildConfig.ANALYTICS_APPLICATION_ID);
            }
        });
    }

    /**
     * Called from native code (NumberTest.cpp) when the learner selects one of the presented
     * numbers.
     */
    public static void reportNumeracyAssessmentEvent(final int number, final int optionA,
            final int optionB, final int optionC, final int selected, final int timeSpentMs) {
        final Context context = getContext();
        // Native code runs on the GL thread, while the library may show a Toast
        ((Activity) context).runOnUiThread(new Runnable() {
            @Override
            public void run() {
                JSONObject additionalData = new JSONObject();
                try {
                    additionalData.put("number_values", new JSONArray().put(number));
                    additionalData.put("number_values_presented",
                            new JSONArray().put(optionA).put(optionB).put(optionC));
                    additionalData.put("number_value_selected", selected);
                } catch (JSONException e) {
                    throw new IllegalStateException(e);
                }
                AssessmentEventUtil.INSTANCE.reportNumeracyAssessmentEvent(
                        NumeracySkill.ONE_TO_ONE_CORRESPONDENCE,
                        selected == number ? 1.0f : 0.0f,
                        timeSpentMs,
                        additionalData,
                        context.getApplicationContext(),
                        BuildConfig.ANALYTICS_APPLICATION_ID);
            }
        });
    }
}
