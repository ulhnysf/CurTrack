// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    // Temporary security overrides for transitive build dependencies.
    // Remove when compatible AGP releases resolve patched versions.
    configurations.getByName("classpath").resolutionStrategy.force(
        "org.bouncycastle:bcprov-jdk18on:1.85",
        "org.bouncycastle:bcpkix-jdk18on:1.85",
        "org.bouncycastle:bcutil-jdk18on:1.85",
        "org.jdom:jdom2:2.0.6.1",
        "org.bitbucket.b_c:jose4j:0.9.6",
        "org.apache.commons:commons-lang3:3.18.0",
        "com.google.guava:guava:33.7.2-jre"
    )
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}