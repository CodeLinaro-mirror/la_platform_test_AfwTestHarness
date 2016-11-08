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

package com.android.afwtest.suwpoprovisioning;

import static org.junit.Assert.assertTrue;

import android.support.test.runner.AndroidJUnit4;

import com.android.afwtest.common.AccountManagerUtils;
import com.android.afwtest.common.test.TestConfig;
import com.android.afwtest.uiautomator.provisioning.AutomationDriver;
import com.android.afwtest.uiautomator.test.AbstractTestCase;
import com.android.afwtest.uiautomator.test.AfwTestUiWatcher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Test Profile Owner provisioning flow from Setup Wizard.
 */
@RunWith(AndroidJUnit4.class)
public class SuwPoProvisioningTest extends AbstractTestCase {

    /**
     * {@inheritDoc}
     */
    @Before
    public void setUp() throws Exception {
        AfwTestUiWatcher.register(getUiDevice());
    }

    /**
     * {@inheritDoc}
     */
    @After
    public void tearDown() throws Exception {
        AfwTestUiWatcher.unregister(getUiDevice());
    }

    @Test
    public void testPoProvisioning() throws Exception {

        AccountManagerUtils.startAddGoogleAccountActivity(getContext(), true);

        AutomationDriver runner = new AutomationDriver(getUiDevice());
        assertTrue("SuW PO provisioning didn't finish",
                runner.runSuwPoProvisioning(TestConfig.getDefault()));
    }
}
