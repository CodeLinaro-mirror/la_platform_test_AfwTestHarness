/*
 * Copyright (C) 2016 The Android Open Source Project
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
package com.android.cts.tradefed.testtype;

import com.android.afwtest.tradefed.TestConfig;
import com.android.compatibility.common.util.AbiUtils;
import com.android.cts.tradefed.build.CtsBuildHelper;
import com.android.ddmlib.Log;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.device.DeviceNotAvailableException;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.result.ITestInvocationListener;
import com.android.tradefed.testtype.IAbi;
import com.android.tradefed.testtype.IBuildReceiver;
import com.android.tradefed.testtype.InstrumentationTest;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.TimeUnit;

/**
 * An {@link InstrumentationTest} that will install CTS apks
 * before test execution, and uninstall on execution completion.
 */
public class CtsInstrumentationApkTest extends InstrumentationTest implements IBuildReceiver {

    private static final String LOG_TAG = "afwtest.CtsInstrumentationApkTest";

    // Default execution timeout for afw test packages
    private static final long TEST_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(10);

    // 1 min in milliseconds
    private static final long ONE_MIN_MS = TimeUnit.MINUTES.toMillis(1);

    /** ADB shell command to disable package verification. */
    private static final String ADB_SHELL_CMD_DISABLE_PKG_VERIFY =
            "settings put global package_verifier_enable 0";


    /** The file names of the CTS apks to install */
    private Collection<String> mInstallFileNames = new ArrayList<String>();
    private Collection<String> mUninstallPackages = new ArrayList<String>();
    protected CtsBuildHelper mCtsBuild = null;
    protected IAbi mAbi = null;

    /**
     * @param abi the ABI to run the test on
     */
    public void setAbi(IAbi abi) {
        mAbi = abi;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setBuild(IBuildInfo build) {
        mCtsBuild = CtsBuildHelper.createBuildHelper(build);
    }

    /**
     * Add an apk to install.
     *
     * @param apkFileName the apk file name
     * @param packageName the apk's Android package name
     */
    public void addInstallApk(String apkFileName, String packageName) {
        mInstallFileNames.add(apkFileName);
        mUninstallPackages.add(packageName);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void run(final ITestInvocationListener listener)
            throws DeviceNotAvailableException {
        ITestDevice testDevice = getDevice();

        Log.d(LOG_TAG, "Running customized CtsInstrumentationRunner.");

        if (testDevice == null) {
            Log.e(LOG_TAG, "Missing device.");
            return;
        }
        if (mCtsBuild == null) {
            Log.e(LOG_TAG, "Missing build");
            return;
        }

        // Disable package verification in case it was not done.
        Log.i(LOG_TAG, testDevice.executeShellCommand(ADB_SHELL_CMD_DISABLE_PKG_VERIFY));

        boolean success = true;
        for (String apkFileName : mInstallFileNames) {
            Log.d(LOG_TAG, String.format("Installing %s on %s", apkFileName,
                    testDevice.getSerialNumber()));
            try {
                File apkFile = mCtsBuild.getTestApp(apkFileName);
                String errorCode = null;
                String[] options = {AbiUtils.createAbiFlag(mAbi.getName())};
                errorCode = testDevice.installPackage(apkFile, true, options);
                if (errorCode != null) {
                    Log.e(LOG_TAG, String.format("Failed to install %s on %s. Reason: %s",
                          apkFileName, testDevice.getSerialNumber(), errorCode));
                    success = false;
                }
            } catch (FileNotFoundException e) {
                Log.e(LOG_TAG, String.format("Could not find file %s", apkFileName));
                success = false;
            }
        }
        if (success) {
            long testTimeout =
                    TimeUnit.MINUTES.toMillis(TestConfig.getInstance().getTestTimeoutMin(0));
            if (testTimeout == 0) {
                testTimeout = TEST_TIMEOUT_MS +
                        TestConfig.getInstance().getTimeoutSize() * ONE_MIN_MS * 5;
            }
            Log.i(LOG_TAG, String.format("Instrumentation test timeout = %d seconds",
                    TimeUnit.MILLISECONDS.toSeconds(testTimeout)));

            super.setTestTimeout((int)testTimeout);
            // Shell timeout must be larger than test timeout
            super.setShellTimeout(testTimeout + ONE_MIN_MS);
            super.run(listener);
        }
        for (String packageName : mUninstallPackages) {
            Log.d(LOG_TAG, String.format("Uninstalling %s on %s", packageName,
                    testDevice.getSerialNumber()));
            testDevice.uninstallPackage(packageName);
        }
    }
}
