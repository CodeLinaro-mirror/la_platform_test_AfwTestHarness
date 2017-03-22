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

package com.android.afwtest.tradefed.targetprep;

import com.android.afwtest.tradefed.targetprep.logcat.LogcatEventParserMain;
import com.android.afwtest.tradefed.targetprep.logcat.LogcatEventProcessor;
import com.android.afwtest.tradefed.targetprep.logcat.LogcatException;
import com.android.afwtest.tradefed.targetprep.logcat.ProtobufLogcatEventProcessor;
import com.android.afwtest.tradefed.utils.StreamDiscarder;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.config.Option;
import com.android.tradefed.config.OptionClass;
import com.android.tradefed.device.DeviceNotAvailableException;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.log.LogUtil.CLog;
import com.android.tradefed.targetprep.BuildError;
import com.android.tradefed.targetprep.ITargetCleaner;
import com.android.tradefed.targetprep.TargetSetupError;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/**
 * Target cleaner that parses 'adb logcat -b events' command's output.
 */
@OptionClass(alias = "afw-test-logcat-event-logger")
public class AfwTestLogcatEventProcessor implements ITargetCleaner {

    // Logcat process from which events are read.
    private Process mLogcatProcess;

    // Thread of the event parser.
    private Thread mParserMain;

    // Thread to read and discard logcat's stderr to prevent pipe buffer overflow.
    private Thread mLogcatErrDiscarder;

    // Instantiated event processor.
    private LogcatEventProcessor mEventProcessor;

    @Option(name = "events-to-process",
            description = "Set of events to process",
            mandatory = true)
    private Set<String> mEventsToProcess = new HashSet<>();

    /**
     * {@inheritDoc}
     */
    @Override
    public void setUp(ITestDevice iTestDevice, IBuildInfo iBuildInfo)
            throws TargetSetupError, BuildError, DeviceNotAvailableException {

        try {
            mEventProcessor = new ProtobufLogcatEventProcessor();
            mEventProcessor.init(iTestDevice, iBuildInfo);
            mEventProcessor.setEventsToProcess(mEventsToProcess);

            startLogcat(iTestDevice.getSerialNumber());
            mParserMain = new Thread(new LogcatEventParserMain(mLogcatProcess.getInputStream(),
                    mEventProcessor));
            mParserMain.start();
            mLogcatErrDiscarder = new Thread(new StreamDiscarder(mLogcatProcess.getErrorStream()));
            mLogcatErrDiscarder.start();
        } catch (Exception e) {
            // Clean up everything in case of any failure.
            // Just call tearDown to avoid code duplication.
            tearDown(iTestDevice, iBuildInfo, e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void tearDown(ITestDevice iTestDevice, IBuildInfo iBuildInfo, Throwable throwable)
            throws DeviceNotAvailableException {
        if (mLogcatProcess != null) {
            mLogcatProcess.destroy();
            try {
                mLogcatProcess.waitFor();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (mParserMain != null) {
            try {
                mParserMain.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (mLogcatErrDiscarder != null) {
            try {
                mLogcatErrDiscarder.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (mEventProcessor != null) {
            try {
                mEventProcessor.destroy();
            } catch (LogcatException e) {
                CLog.e(e);
            }
        }
    }

    /**
     * Starts new logcat process to capture events from device.
     *
     * @param serial serial number of a device.
     * @throws TargetSetupError if could not create new logcat process.
     */
    private void startLogcat(String serial) throws TargetSetupError {
        ProcessBuilder pb = new ProcessBuilder("adb", "-s", serial, "logcat", "-b", "events");
        try {
            mLogcatProcess = pb.start();
        } catch (IOException e) {
            throw new TargetSetupError("Could not start logcat to capture events.", e);
        }
    }
}
