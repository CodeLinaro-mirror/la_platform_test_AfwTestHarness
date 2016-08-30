package com.android.afwtest.tradefed.targetprep;

import com.android.tradefed.build.IBuildInfo;
import com.android.tradefed.config.Option;
import com.android.tradefed.config.OptionClass;
import com.android.tradefed.device.DeviceNotAvailableException;
import com.android.tradefed.device.ITestDevice;
import com.android.tradefed.targetprep.ITargetCleaner;
import com.android.tradefed.targetprep.ITargetPreparer;
import com.android.tradefed.targetprep.TargetSetupError;
import com.android.tradefed.util.FileUtil;
import com.android.cts.tradefed.targetprep.CtsApkInstaller;

import java.io.File;
/**
 * A {@link ITargetPreparer} that creates a managed profile in the testing device.
 */
@OptionClass(alias = "afw-test-create-managed-profile")
public class AfwTestManagedProfileCreator implements ITargetPreparer {

    @Option(name = "remove-after-test",
            description = "Remove work profile after test.")
    private boolean mRemoveAfterTest = true;

    @Option(name = "profile-owner",
            description = "Profile owner to set.")
    private String mProfileOwner = null;

    @Option(name = "profile-owner-apk",
            description = "Profile owner apk path.")
    private String mProfileOwnerPackage = null;

    /* UserID for user in managed profile.*/
    private int managedProfileUserId;


    /**
     * {@inheritDoc}
     */
    @Override
    public void setUp(ITestDevice device, IBuildInfo buildInfo)
            throws TargetSetupError, DeviceNotAvailableException {

        String pmCommand = "pm create-user --profileOf 0 --managed "
                + "TestProfile_" + System.currentTimeMillis();
        String pmCommandOutput = device.executeShellCommand(pmCommand);

        // Extract the id of the new user.
        String[] pmCmdTokens = pmCommandOutput.split("\\s+");
        if (!pmCmdTokens[0].contains("Success:")) {
            throw new TargetSetupError("Managed profile creation failed.");
        }
        managedProfileUserId = Integer.parseInt(pmCmdTokens[pmCmdTokens.length-1]);

        // Start managed profile user.
        device.startUser(managedProfileUserId);

        if (mProfileOwner != null) {
            String command = "dpm set-profile-owner --user " + managedProfileUserId + " " +
                    mProfileOwner;
            String commandOutput = device.executeShellCommand(command);
            String[] cmdTokens = commandOutput.split("\\s+");
            if (!cmdTokens[0].contains("Success:")) {
                throw new RuntimeException(String.format("Fail to setup %s as profile owner.",
                        mProfileOwner));
            }
        }

        // Reboot device to create the apps in managed profile.
        device.reboot();
        device.waitForDeviceAvailable();
    }
}
