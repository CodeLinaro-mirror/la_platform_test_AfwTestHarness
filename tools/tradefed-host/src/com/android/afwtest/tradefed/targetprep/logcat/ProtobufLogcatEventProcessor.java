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

import static com.android.afwtest.tradefed.targetprep.logcat.nano.Metrics.BuildFingerprint;
import static com.android.afwtest.tradefed.targetprep.logcat.nano.Metrics.DeviceInfo;
import static com.android.afwtest.tradefed.targetprep.logcat.nano.Metrics.InvocationMetrics;
import static com.android.internal.logging.nano.MetricsProto.MetricsEvent;

import com.android.compatibility.common.tradefed.build.CompatibilityBuildHelper;
import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.device.DeviceNotAvailableException;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.log.LogUtil.CLog;
import com.android.tradefed.targetprep.TargetSetupError;
import com.google.protobuf.nano.MessageNano;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Logcat event processor that collects Manged Provisioning specific events and outputs them
 * as protocol buffer.
 */
public final class ProtobufLogcatEventProcessor implements LogcatEventProcessor {

    // List of collected metrics.
    private List<InvocationMetrics.InvocationMetric> mMetrics = new ArrayList<>();
    // Helper to get directory to write the output.
    private CompatibilityBuildHelper mBuildHelper;
    // Descriptor of the device in which the test is running.
    private ITestDevice mTestDevice;
    // Information about the build currently installed on the device.
    private IBuildInfo mBuildInfo;
    // Set of events that are Manged Provisioning related metrics to be processed.
    private Set<Integer> mEventsToProcess = new HashSet<>();

    /**
     * {@inheritDoc}
     */
    @Override
    public void init(ITestDevice iTestDevice, IBuildInfo iBuildInfo) throws TargetSetupError {
        mBuildHelper = new CompatibilityBuildHelper(iBuildInfo);
        mTestDevice = iTestDevice;
        mBuildInfo = iBuildInfo;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void destroy() throws LogcatException {
        FileOutputStream os = null;
        try {
            InvocationMetrics metrics = new InvocationMetrics();
            metrics.timestampMillis = System.currentTimeMillis();
            metrics.deviceInfo = getDeviceInfo();
            metrics.metrics = mMetrics.toArray(InvocationMetrics.InvocationMetric.emptyArray());

            File logsDir = mBuildHelper.getLogsDir();
            // createTempFile generates unique file name.
            File resultFile = File.createTempFile("provisioning_metrics_", ".pbuf", logsDir);
            os = new FileOutputStream(resultFile);
            os.write(MessageNano.toByteArray(metrics));
        } catch (IOException e) {
            throw new LogcatException("Cannot save collected metrics.", e);
        } finally {
            if (os != null) {
                try {
                    os.close();
                } catch (IOException ignore) {}
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void accept(Integer eventId, String value) {
        if (mEventsToProcess.contains(eventId)) {
            InvocationMetrics.InvocationMetric metric = new InvocationMetrics.InvocationMetric();
            metric.metricType = eventId;
            metric.metricValue = value;
            mMetrics.add(metric);
        }
    }

    /**
     * Sets the set of events to be emitted to metrics file.
     *
     * @param events set of events to be emitted to metrics file.
     */
    @Override
    public void setEventsToProcess(Set<String> events) {
        Class<MetricsEvent> eventsClass = MetricsEvent.class;
        for (Field field : eventsClass.getFields()) {
            if (events.contains(field.getName())) {
                try {
                    Integer fieldValue = (Integer) field.get(null);
                    mEventsToProcess.add(fieldValue);
                } catch (IllegalAccessException ignore) {}
            }
        }
    }

    /**
     * Collects information about the device on which invocation happened.
     *
     * @return information about the device on which invocation happened.
     */
    private DeviceInfo getDeviceInfo() {
        final Map<String, String> buildAttrs = mBuildInfo.getBuildAttributes();
        BuildFingerprint buildFingerprint = new BuildFingerprint();
        buildFingerprint.productBrand = buildAttrs.get("cts:build_brand");
        buildFingerprint.productName = buildAttrs.get("cts:build_product");
        buildFingerprint.productDevice = buildAttrs.get("cts:build_device");
        buildFingerprint.platformVersion = buildAttrs.get("cts:build_version_release");
        buildFingerprint.release = buildAttrs.get("cts:build_id");
        buildFingerprint.versionIncremental = buildAttrs.get("cts:build_version_incremental");
        buildFingerprint.type = buildAttrs.get("cts:build_type");
        buildFingerprint.tags = buildAttrs.get("cts:build_tags");

        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.buildFingerprint = buildFingerprint;
        deviceInfo.apiLevel = Long.parseLong(buildAttrs.get("cts:build_version_sdk"));
        try {
            deviceInfo.gmsVersion = mTestDevice
                .getAppPackageInfo("com.google.android.gms")
                .getVersionName();
        } catch (DeviceNotAvailableException e) {
            CLog.e(e);
            deviceInfo.gmsVersion = "N/A";
        }

        return deviceInfo;
    }
}
