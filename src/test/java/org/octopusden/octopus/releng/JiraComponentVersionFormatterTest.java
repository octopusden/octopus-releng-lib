package org.octopusden.octopus.releng;

import org.octopusden.octopus.releng.dto.ComponentVersion;
import org.octopusden.octopus.releng.dto.JiraComponent;
import org.octopusden.octopus.releng.dto.JiraComponentVersion;
import org.octopusden.releng.versions.ComponentVersionFormat;
import org.junit.jupiter.api.Test;
import org.octopusden.releng.versions.VersionNames;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.octopusden.octopus.releng.JiraComponentVersionProvider.getJiraComponentVersion;

class JiraComponentVersionFormatterTest {

    private static final VersionNames VERSION_NAMES = new VersionNames(
            "serviceBranch", "service", "minor"
    );
    private final JiraComponentVersionFormatter jiraComponentVersionFormatter = new JiraComponentVersionFormatter(VERSION_NAMES);
    private final JiraComponentVersion jiraComponentVersion = getJiraComponentVersion(jiraComponentVersionFormatter, false);

    @Test
    void testGetJiraComponentVersion() {
        assertEquals("testcomponent-2.15.1505.147", jiraComponentVersion.getBuildVersion());
    }

    @Test
    void testGetLineVersion() {
        assertEquals("testcomponent-Line.2.15", jiraComponentVersionFormatter.getLineVersion(jiraComponentVersion));
    }

    @Test
    void testNotMatchesWithNullBuildVersionFormat() {
        JiraComponentVersion jiraComponentVersion = getJiraComponentVersionWithNullBuildVersion();
        assertFalse(jiraComponentVersionFormatter.matchesBuildVersionFormat(jiraComponentVersion, "1.2.3"));
    }

    @Test
    void testMatchesMajorVersionFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesMajorVersionFormat(jiraComponentVersion, "testcomponent-2.15"));
    }

    @Test
    void testDoesNotMatcherMajorVersionFormat() {
        assertFalse(jiraComponentVersionFormatter.matchesMajorVersionFormat(jiraComponentVersion, "testcomponent-2.15.2"));

    }

    @Test
    void testMatchesReleaseVersionFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesReleaseVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505"));
    }

    @Test
    void testDoesNotMatcherReleaseVersionFormat() {
        assertFalse(jiraComponentVersionFormatter.matchesReleaseVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505.147"));
    }

    @Test
    void testMatchesBuildVersionFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesBuildVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505.147"));
    }

    @Test
    void testDoesNotMatcherBuildVersionFormat() {
        assertFalse(jiraComponentVersionFormatter.matchesBuildVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505.147.1128"));
    }

    @Test
    void testMajorVersionMatchesAnyFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15"));
    }

    @Test
    void testReleaseVersionMatchesAnyFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15.1505"));
    }

    @Test
    void testRCVersionMatchesAnyFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15.1505_RC"));
    }

    @Test
    void testRCVersionMatchesRC() {
        assertTrue(jiraComponentVersionFormatter.matchesRCVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505_RC"));
    }

    @Test
    void testBuildNumberMatchesAnyFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15.1505.147-1128"));
    }

    @Test
    void testHotfixMatchesAnyFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15.1505.147-1128"));
    }

    @Test
    void testHotfixMatchesHotfixFormat() {
        assertTrue(jiraComponentVersionFormatter.matchesHotfixVersionFormat(jiraComponentVersion, "testcomponent-2.15.1505.147-1128"));
    }

    @Test
    void testIncorrectVersionDoesNotMatchesAnyFormat() {
        assertFalse(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "testcomponent-2.15.1505.147.1128"));
    }

    @Test
    void testNonStrictAnyMatcher() {
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "2.15.1505.147-1128", false));
        assertTrue(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "2.15.1505", false));
        assertFalse(jiraComponentVersionFormatter.matchesAny(jiraComponentVersion, "2", false));
    }

    // $service and $minor are plain variables here (the computed ones are $serviceC and $minorC), so
    // a strict match of "2.2.1" against $major.$minor.$service holds.
    private final JiraComponentVersionFormatter normalizationFormatter =
            new JiraComponentVersionFormatter(new VersionNames("serviceCBranch", "serviceC", "minorC"));

    @Test
    void testNormalizationFormatOfShortVersionIsTheMajorFormat() {
        // "2.2" has fewer parts than the release format, so non-strict normalization falls
        // through to the major format; its literal replaces the minor part.
        JiraComponent component = componentWithFormats("$major.0", "$major.$minor.$service", null, "$major", null);
        assertEquals("$major.0", normalizationFormatter.getNormalizationFormat(component, "2.2", false, false));
        assertEquals("2.0", normalizationFormatter.normalizeVersion(component, "2.2", false, false));
    }

    @Test
    void testNormalizationFormatFollowsTheFormatOrder() {
        JiraComponent component = componentWithFormats("$major.$minor", "$major.$minor.$service", "$major.$minor.$service.$fix",
                "$major", "$major.$minor.$service-$fix");
        assertEquals("$major.$minor.$service-$fix",
                normalizationFormatter.getNormalizationFormat(component, "2.2.1-3", false, true));
        assertEquals("$major.$minor.$service.$fix",
                normalizationFormatter.getNormalizationFormat(component, "2.2.1-3", false, false));
        assertEquals("$major.$minor.$service",
                normalizationFormatter.getNormalizationFormat(component, "2.2.1_RC", true, false));
        assertEquals("$major.$minor.$service",
                normalizationFormatter.getNormalizationFormat(component, "2.2.1", true, false));
        assertEquals("$major.$minor",
                normalizationFormatter.getNormalizationFormat(component, "2.2", false, false));
    }

    @Test
    void testNormalizationFormatFallsBackToTheLineFormat() {
        JiraComponent component = componentWithFormats("$major.$minor", "$major.$minor.$service", null, "$major", null);
        assertEquals("$major", normalizationFormatter.getNormalizationFormat(component, "2", false, false));
        assertEquals("2", normalizationFormatter.normalizeVersion(component, "2", false, false));
    }

    @Test
    void testNoNormalizationFormat() {
        JiraComponent component = componentWithFormats("$major.$minor", "$major.$minor.$service", null, null, null);
        assertNull(normalizationFormatter.getNormalizationFormat(component, "2", true, false));
        assertNull(normalizationFormatter.normalizeVersion(component, "2", true, false));
        assertNull(normalizationFormatter.getNormalizationFormat(null, "2.2", false, false));
    }

    private static JiraComponent componentWithFormats(String major, String release, String build, String line, String hotfix) {
        return new JiraComponent("C1", "C1", ComponentVersionFormat.create(major, release, build, line, hotfix), null, true, false);
    }

    private JiraComponentVersion getJiraComponentVersionWithNullBuildVersion() {
        ComponentVersionFormat componentVersionFormat = ComponentVersionFormat.create("$major.$minor", "$major.$minor.$service-$fix",
                null, null, null);
        JiraComponent jiraComponent = new JiraComponent("C1", "C1", componentVersionFormat, null, true, false);
        ComponentVersion componentVersion = ComponentVersion.create("c1", "version");
        return new JiraComponentVersion(
                componentVersion,
                jiraComponent,
                jiraComponentVersionFormatter
        );
    }
}
