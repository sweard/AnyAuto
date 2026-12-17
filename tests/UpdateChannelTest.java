package com.mag.anyauto;

/** Run with assertions against each staged build and its expected channel name. */
public class UpdateChannelTest {
    public static void main(String[] args) {
        UpdateChannel expected = UpdateChannel.valueOf(args.length == 0 ? "LOCAL" : args[0]);
        assert UpdateChannel.CURRENT == expected;
        assert UpdateChannel.RELEASES_API.equals("https://api.github.com/repos/sweard/AnyAuto/releases/latest");
        assert UpdateChannel.RELEASES_PAGE.equals("https://github.com/sweard/AnyAuto/releases/latest");
        assert UpdateChannel.PLAY_PAGE.endsWith("?id=com.zole.anyauto");
        assert UpdateChannel.matchesAsset("0.18.1", "AnyAuto-0.18.1-universal.apk");
        assert !UpdateChannel.matchesAsset("0.18.1", "AnyAuto-0.18.1-debug.apk");
        assert !UpdateChannel.matchesAsset("0.18.1", "AnyAuto-0.18-universal.apk");
        assert !UpdateChannel.matchesAsset("0.18.1", "AnyAuto-0.18.1-universal.aab");
        System.out.println("Update channel tests passed for " + expected);
    }
}
