/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.afwtest.tradefed.targetprep.logcat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runnable for a thread parsing logcat events parallel to test execution.
 */
public final class LogcatEventParserMain implements Runnable {

    // Sample event string:
    // 03-01 14:30:12.634   788  2845 I sysui_action: [325,4706]
    private static final Pattern EVENT_PATTERN = Pattern.compile("sysui_action: \\[(\\d+),(.+)\\]");

    private final InputStream mStream;
    private final BiConsumer<Integer, String> mEventConsumer;

    public LogcatEventParserMain(InputStream stream, BiConsumer<Integer, String> eventConsumer) {
        mStream = stream;
        mEventConsumer = eventConsumer;
    }

    @Override
    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(mStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = EVENT_PATTERN.matcher(line);
                if (!matcher.find()) {
                    continue;
                }
                mEventConsumer.accept(Integer.parseInt(matcher.group(1)), matcher.group(2));
            }
        } catch (IOException e) {
            throw new RuntimeException("Cannot read logcat output.", e);
        }
    }
}
