package org.worldcup.scoreboard;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/** Runs every scenario in {@code src/test/resources/features}. */
@Suite(failIfNoTests = false)
@IncludeEngines("cucumber")
@SelectPackages("features")
class RunCucumberTest {}
