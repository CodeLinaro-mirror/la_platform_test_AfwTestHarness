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

import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.targetprep.TargetSetupError;

import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Interface for classes used to process parsed logcat events.
 */
public interface LogcatEventProcessor extends BiConsumer<Integer, String> {

    /**
     * Initializes event processor.
     *
     * @param iTestDevice current {@link ITestDevice}.
     * @param iBuildInfo current {@link IBuildInfo}.
     * @throws TargetSetupError if initialization has failed.
     */
    default void init(ITestDevice iTestDevice, IBuildInfo iBuildInfo) throws TargetSetupError {

    }

    /**
     * Destroys event processor.
     */
    default void destroy() throws LogcatException {

    }

    /**
     * Sets the set of events to process.
     *
     * @param events set of events to process.
     */
    void setEventsToProcess(Set<String> events);
}
