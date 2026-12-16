
var currentModuleFields = [];

var mandatoryConfigContextPath =
    window.CWFM_CONTEXT_PATH || "/CWFM";


/*
 * Check whether Mandatory Configuration page exists.
 */
function isMandatoryConfigurationPage() {

    return document.getElementById(
        "mandatoryConfigurationPage"
    ) !== null;

}


/*
 * Display success/error message.
 */
function showConfigMessage(message, success) {

    var element = document.getElementById("configMessage");

    if (!element) {
        console.error("configMessage element not found.");
        return;
    }

    element.className = success
        ? "text-success mt-3"
        : "text-danger mt-3";

    element.textContent = message;

}


/*
 * Get AJAX error message.
 */
function getConfigErrorMessage(xhr) {

    if (xhr.status === 401 || xhr.status === 403) {
        return "Session expired or access denied. Please log in again.";
    }

    try {

        var response = JSON.parse(xhr.responseText);

        if (response.message) {
            return response.message;
        }

    } catch (error) {
        // Use default message.
    }

    return "Unable to process your request. Please try again.";

}


/*
 * Setup button click.
 *
 * Reads the module selected in your existing JSP dropdown:
 * id="moduleId"
 *
 * Calls:
 * GET /dynamicFieldConfiguration/getConfiguration/{moduleId}
 */
function loadModuleConfiguration() {

    if (!isMandatoryConfigurationPage()) {
        return;
    }

    var moduleSelect = document.getElementById("moduleId");

    var configurationArea =
        document.getElementById("configurationArea");

    if (!moduleSelect || !configurationArea) {

        console.error("Mandatory Configuration elements not found.");

        return;
    }

    var moduleId = moduleSelect.value;

    // Validate module selection.
    if (!moduleId) {

        currentModuleFields = [];

        configurationArea.style.display = "none";

        showConfigMessage("Please select a module.", false);

        return;
    }

    // Hide previous configuration while loading.
    currentModuleFields = [];

    configurationArea.style.display = "none";

    showConfigMessage("Loading module fields...", true);


    // AJAX request.
    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function() {

        if (xhr.readyState == 4) {

            if (xhr.status == 200) {

                try {

                    var fields = JSON.parse(xhr.responseText);

                    if (!Array.isArray(fields) || fields.length === 0) {

                        currentModuleFields = [];

                        configurationArea.style.display = "none";

                        document.getElementById("tabsContainer")
                            .replaceChildren();

                        showConfigMessage(
                            "No tabs or fields are mapped to this module.",
                            false
                        );

                        return;
                    }

                    // Store module fields.
                    currentModuleFields = fields;

                    // Display fields tab-wise.
                    renderConfigurationTabs(fields);

                    configurationArea.style.display = "flex";

                    showConfigMessage(
                        "Module fields loaded successfully.",
                        true
                    );

                } catch (error) {

                    currentModuleFields = [];

                    configurationArea.style.display = "none";

                    console.error(
                        "Configuration response error:",
                        error
                    );

                    showConfigMessage(
                        "Unable to process module configuration response.",
                        false
                    );

                }

            } else {

                currentModuleFields = [];

                configurationArea.style.display = "none";

                console.error(
                    "Configuration loading failed:",
                    xhr.status,
                    xhr.responseText
                );

                showConfigMessage(
                    getConfigErrorMessage(xhr),
                    false
                );

            }

        }

    };

    xhr.open(
        "GET",
        mandatoryConfigContextPath +
        "/dynamicFieldConfiguration/getConfiguration/" +
        encodeURIComponent(moduleId),
        true
    );

    xhr.setRequestHeader("Accept", "application/json");

    xhr.send();

}


/*
 * Display fields tab-wise.
 */
function renderConfigurationTabs(fields) {

    var container = document.getElementById("tabsContainer");

    if (!container) {

        console.error("tabsContainer element not found.");

        return;
    }

    container.replaceChildren();

    var groupedTabs = new Map();

    fields.forEach(function(field) {

        if (!groupedTabs.has(field.tabId)) {

            groupedTabs.set(field.tabId, {
                tabName: field.tabName,
                fields: []
            });

        }

        groupedTabs.get(field.tabId).fields.push(field);

    });


    groupedTabs.forEach(function(tab, tabId) {

        var tabDiv = document.createElement("div");

        tabDiv.className = "field-tab";


        // Tab heading.
        var heading = document.createElement("h5");

        heading.textContent = tab.tabName;

        tabDiv.appendChild(heading);


        tab.fields.forEach(function(field) {

            var row = document.createElement("div");

            row.className = "row field-row align-items-center";


            // Field name.
            var nameColumn = document.createElement("div");

            nameColumn.className = "col-md-5";


            var name = document.createElement("div");

            name.className = "field-name";

            name.textContent = field.fieldName;


            var meta = document.createElement("div");

            meta.className = "field-meta";

            meta.textContent =
                field.fieldCode + " | " + field.inputType;


            nameColumn.appendChild(name);

            nameColumn.appendChild(meta);


            // Mandatory / Non-Mandatory.
            var mandatoryColumn = document.createElement("div");

            mandatoryColumn.className =
                "col-md-7 mandatory-choice";


            // Mandatory radio.
            var mandatoryLabel = document.createElement("label");

            var mandatoryRadio = document.createElement("input");

            mandatoryRadio.type = "radio";

            mandatoryRadio.name = "field_" + field.fieldId;

            mandatoryRadio.value = "true";

            mandatoryRadio.checked =
                field.mandatory === true ||
                field.mandatory === 1 ||
                field.mandatory === "true";


            mandatoryLabel.appendChild(mandatoryRadio);

            mandatoryLabel.appendChild(
                document.createTextNode(" Mandatory ")
            );


            // Non-Mandatory radio.
            var optionalLabel = document.createElement("label");

            var optionalRadio = document.createElement("input");

            optionalRadio.type = "radio";

            optionalRadio.name = "field_" + field.fieldId;

            optionalRadio.value = "false";

            optionalRadio.checked = !mandatoryRadio.checked;


            optionalLabel.appendChild(optionalRadio);

            optionalLabel.appendChild(
                document.createTextNode(" Non-Mandatory ")
            );


            mandatoryColumn.appendChild(mandatoryLabel);

            mandatoryColumn.appendChild(optionalLabel);


            row.appendChild(nameColumn);

            row.appendChild(mandatoryColumn);

            tabDiv.appendChild(row);

        });


        container.appendChild(tabDiv);

    });

}


/*
 * Save Mandatory / Non-Mandatory configuration.
 *
 * Calls:
 * POST /dynamicFieldConfiguration/saveConfiguration
 */
function saveConfiguration() {

    if (!isMandatoryConfigurationPage()) {
        return;
    }

    var moduleSelect = document.getElementById("moduleId");

    if (!moduleSelect) {

        showConfigMessage(
            "Module selection element not found.",
            false
        );

        return;
    }

    var moduleId = Number(moduleSelect.value);

    if (!moduleId || currentModuleFields.length === 0) {

        showConfigMessage(
            "Load a module and its fields before saving.",
            false
        );

        return;
    }


    var configuredFields = [];


    for (var i = 0; i < currentModuleFields.length; i++) {

        var field = currentModuleFields[i];

        var selected = document.querySelector(
            'input[name="field_' + field.fieldId + '"]:checked'
        );

        if (!selected) {

            showConfigMessage(
                "Select Mandatory or Non-Mandatory for " +
                field.fieldName,
                false
            );

            return;
        }

        configuredFields.push({

            fieldId: field.fieldId,

            mandatory: selected.value === "true"

        });

    }


    var request = {

        moduleId: moduleId,

        fields: configuredFields

    };


    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function() {

        if (xhr.readyState == 4) {

            if (xhr.status == 200) {

                try {

                    var result = JSON.parse(xhr.responseText);

                    showConfigMessage(
                        result.message ||
                        "Configuration saved successfully.",
                        true
                    );

                    // Reload saved configuration.
                    loadModuleConfiguration();

                } catch (error) {

                    console.error("Save response error:", error);

                    showConfigMessage(
                        "Unable to process save response.",
                        false
                    );

                }

            } else {

                console.error(
                    "Configuration save failed:",
                    xhr.status,
                    xhr.responseText
                );

                showConfigMessage(
                    getConfigErrorMessage(xhr),
                    false
                );

            }

        }

    };

    xhr.open(
        "POST",
        mandatoryConfigContextPath +
        "/dynamicFieldConfiguration/saveConfiguration",
        true
    );

    xhr.setRequestHeader("Content-Type", "application/json");

    xhr.setRequestHeader("Accept", "application/json");

    xhr.send(JSON.stringify(request));

}
function clearConfigMessage() {

    var element = document.getElementById("configMessage");

    if (element) {
        element.textContent = "";
        element.className = "";
    }

}