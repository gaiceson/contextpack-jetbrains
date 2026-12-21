package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Validates META-INF/plugin.xml structure and key descriptor fields. */
class PluginDescriptorTest {
    private static Document doc;

    @BeforeAll
    static void load() throws Exception {
        try (InputStream in = PluginDescriptorTest.class.getResourceAsStream("/META-INF/plugin.xml")) {
            assertNotNull(in, "META-INF/plugin.xml must be on the classpath");
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            doc = f.newDocumentBuilder().parse(in);
        }
    }

    private static String text(String tag) {
        NodeList nl = doc.getElementsByTagName(tag);
        assertTrue(nl.getLength() > 0, "missing <" + tag + ">");
        return nl.item(0).getTextContent().trim();
    }

    @Test
    void identityFields() {
        assertEquals("com.ohtoson.contextpack", text("id"));
        assertTrue(text("name").contains("ContextPack"));
        Element vendor = (Element) doc.getElementsByTagName("vendor").item(0);
        assertEquals("Ohtoson", vendor.getTextContent().trim());
        assertTrue(vendor.getAttribute("url").contains("github.com/gaiceson/contextpack-jetbrains"));
    }

    @Test
    void descriptionAndChangeNotesAreSubstantial() {
        String description = text("description");
        assertTrue(description.length() > 500, "description too short: " + description.length());
        assertTrue(description.contains("Free"));
        assertTrue(description.contains("Pro"));
        assertTrue(description.contains("$19"));
        assertTrue(description.contains("REDACTED"));
        String notes = text("change-notes");
        assertTrue(notes.length() > 100);
        assertTrue(notes.contains("1.0.0"));
    }

    @Test
    void compatibility() {
        Element ideaVersion = (Element) doc.getElementsByTagName("idea-version").item(0);
        assertEquals("241", ideaVersion.getAttribute("since-build"));
        assertEquals("", ideaVersion.getAttribute("until-build"), "until-build should be open-ended (unset)");
        List<String> deps = new ArrayList<>();
        NodeList dl = doc.getElementsByTagName("depends");
        for (int i = 0; i < dl.getLength(); i++) deps.add(dl.item(i).getTextContent().trim());
        assertTrue(deps.contains("com.intellij.modules.platform"));
    }

    @Test
    void extensionsRegistered() {
        Set<String> ids = new HashSet<>();
        NodeList notifications = doc.getElementsByTagName("notificationGroup");
        assertEquals(1, notifications.getLength());
        ids.add(((Element) notifications.item(0)).getAttribute("id"));
        assertTrue(ids.contains("ContextPack"));

        Set<String> services = new HashSet<>();
        NodeList appServices = doc.getElementsByTagName("applicationService");
        for (int i = 0; i < appServices.getLength(); i++) {
            services.add(((Element) appServices.item(i)).getAttribute("serviceImplementation"));
        }
        assertTrue(services.contains("com.ohtoson.contextpack.ContextPackSettingsService"));
        assertTrue(services.contains("com.ohtoson.contextpack.ContextPackLicenseService"));

        NodeList configurables = doc.getElementsByTagName("applicationConfigurable");
        assertEquals(1, configurables.getLength());
        Element conf = (Element) configurables.item(0);
        assertEquals("ContextPack", conf.getAttribute("displayName"));
        assertEquals("com.ohtoson.contextpack.ContextPackConfigurable", conf.getAttribute("instance"));
    }

    @Test
    void actionsAndMenuGroups() {
        Set<String> actionIds = new HashSet<>();
        NodeList actions = doc.getElementsByTagName("action");
        for (int i = 0; i < actions.getLength(); i++) {
            Element a = (Element) actions.item(i);
            actionIds.add(a.getAttribute("id"));
            assertFalse(a.getAttribute("class").trim().isEmpty(), "action class missing for " + a.getAttribute("id"));
        }
        for (String required : List.of(
                "ContextPack.CopyContext", "ContextPack.CopyActiveFile", "ContextPack.Preview",
                "ContextPack.SelectOutputFormat", "ContextPack.SelectPromptWrapper",
                "ContextPack.ActivateLicense", "ContextPack.VerifyLicense", "ContextPack.DeactivateLicense",
                "ContextPack.Upgrade", "ContextPack.LicenseStatus", "ContextPack.OpenSettings")) {
            assertTrue(actionIds.contains(required), "missing action " + required);
        }

        Set<String> groups = new HashSet<>();
        NodeList groupsNl = doc.getElementsByTagName("group");
        for (int i = 0; i < groupsNl.getLength(); i++) groups.add(((Element) groupsNl.item(i)).getAttribute("id"));
        assertTrue(groups.contains("ContextPack.ToolsGroup"));

        Set<String> addedToGroups = new HashSet<>();
        NodeList atg = doc.getElementsByTagName("add-to-group");
        for (int i = 0; i < atg.getLength(); i++) addedToGroups.add(((Element) atg.item(i)).getAttribute("group-id"));
        assertTrue(addedToGroups.contains("ProjectViewPopupMenu"), "right-click Project view registration missing");
        assertTrue(addedToGroups.contains("EditorPopupMenu"));
        assertTrue(addedToGroups.contains("ToolsMenu"));

        NodeList shortcuts = doc.getElementsByTagName("keyboard-shortcut");
        assertTrue(shortcuts.getLength() >= 1, "keyboard shortcut not registered");
        assertEquals("ctrl alt shift C", ((Element) shortcuts.item(0)).getAttribute("first-keystroke"));

        NodeList refs = doc.getElementsByTagName("reference");
        Set<String> refIds = new HashSet<>();
        for (int i = 0; i < refs.getLength(); i++) refIds.add(((Element) refs.item(i)).getAttribute("ref"));
        assertTrue(actionIds.containsAll(refIds), "group references unknown action: " + refIds);
    }

    @Test
    void pluginIconPresent() throws Exception {
        try (InputStream in = PluginDescriptorTest.class.getResourceAsStream("/META-INF/pluginIcon.svg")) {
            assertNotNull(in, "META-INF/pluginIcon.svg missing");
            String svg = new String(in.readAllBytes());
            assertTrue(svg.contains("<svg"));
            assertTrue(svg.contains("width=\"40\""));
        }
    }
}
