package com.mag.anyauto;

/** The release builder sets CURRENT in its staging copy. Both channels use the same package. */
enum UpdateChannel {
    GITHUB, PLAY, LOCAL;

    static final UpdateChannel CURRENT = LOCAL;
    static final String RELEASES_API = "https://api.github.com/repos/sweard/AnyAuto/releases/latest";
    static final String RELEASES_PAGE = "https://github.com/sweard/AnyAuto/releases/latest";
    static final String PLAY_PAGE = "https://play.google.com/store/apps/details?id=com.zole.anyauto";

    static boolean matchesAsset(String version, String name) {
        return ("AnyAuto-" + version + "-universal.apk").equals(name);
    }
}
