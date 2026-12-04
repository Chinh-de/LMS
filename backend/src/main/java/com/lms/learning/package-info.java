@org.springframework.modulith.ApplicationModule(
        displayName = "Learning",
        allowedDependencies = {"course::contracts", "media::contracts", "assessment::contracts",
                "payment::contracts", "identity::contracts", "shared"})
package com.lms.learning;
