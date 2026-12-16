<%@ page import="com.wfd.dot1.cwfm.pojo.MasterUser"%>
<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
	pageEncoding="ISO-8859-1"%>
<%@ page isELIgnored="false"%>
<%@ taglib uri="http://www.springframework.org/tags/form" prefix="f"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt"%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/4.7.0/css/font-awesome.min.css">
    <link rel="stylesheet" type="text/css" href="resources/css/cmsstyles.css"> 
	<script src="resources/js/cms/dynamicFieldSetup.js"></script>
    <script src="resources/js/cms/mandatoryFieldConfiguration.js"></script>

    <style>
 
/* Main page */
#mandatoryConfigurationPage {
    width: 100%;
    height: calc(100vh - 70px);
    min-height: 0;
    padding: 18px 22px;
    box-sizing: border-box;
    /* overflow: hidden; */
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    background: #f5f8f8;
    font-family: Arial, sans-serif;
}

#mandatoryConfigurationPage *,
#mandatoryConfigurationPage *::before,
#mandatoryConfigurationPage *::after {
    box-sizing: border-box;
}

/* Page heading */
#mandatoryConfigurationPage .configuration-page-title {
    margin: 0 0 15px;
    padding-bottom: 12px;
    border-bottom: 1px solid #dce5e5;
    color: #005151;
    font-size: 22px;
    font-weight: 600;
    flex-shrink: 0;
}

/* Module selection */
#mandatoryConfigurationPage .module-selection-panel {
    display: flex;
    align-items: flex-end;
    gap: 18px;
    width: 100%;
    padding: 16px 20px;
    background: #ffffff;
    border: 1px solid #dce6e6;
    border-radius: 8px;
    box-shadow: 0 2px 7px rgba(0, 0, 0, 0.04);
    flex-shrink: 0;
}

#mandatoryConfigurationPage .module-selection-input {
    flex: 1;
    min-width: 0;
}

#mandatoryConfigurationPage .module-selection-input label {
    display: block;
    margin-bottom: 7px;
    color: #344444;
    font-size: 14px;
    font-weight: 600;
}

#mandatoryConfigurationPage .module-selection-input select {
    width: 100%;
    height: 40px;
    padding: 6px 12px;
    border: 1px solid #cbd8d8;
    border-radius: 5px;
    background: #ffffff;
    font-size: 14px;
    color: #333333;
}

#mandatoryConfigurationPage .module-selection-input select:focus {
    outline: none;
    border-color: #008080;
    box-shadow: 0 0 0 3px rgba(0, 128, 128, 0.10);
}

/* Setup button */
#mandatoryConfigurationPage .module-selection-button {
    width: 145px;
    flex-shrink: 0;
}

#mandatoryConfigurationPage .setup-button {
    width: 100%;
    height: 40px;
    border: none;
    border-radius: 5px;
    background: #005151;
    color: #ffffff;
    font-size: 14px;
    font-weight: 600;
}

#mandatoryConfigurationPage .setup-button:hover {
    background: #007070;
    color: #ffffff;
}

/* Message */
#mandatoryConfigurationPage .config-message {
    display: none;
    margin: 10px 0 0;
    padding: 9px 14px;
    border-radius: 5px;
    font-size: 13px;
    flex-shrink: 0;
}

#mandatoryConfigurationPage .config-message.text-success {
    display: block;
    color: #17633b;
    background: #e8f5ed;
    border: 1px solid #b9dfc7;
}

#mandatoryConfigurationPage .config-message.text-danger {
    display: block;
    color: #a12632;
    background: #fff0f0;
    border: 1px solid #efc6c9;
}

/* Configuration panel */
#mandatoryConfigurationPage .configuration-panel {
    flex: 1 1 0;
    min-height: 0;
    width: 100%;
    margin-top: 14px;
    background: #ffffff;
    border: 1px solid #dce6e6;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    display: flex;
    flex-direction: column;
    overflow: hidden;
}

/* Configuration header */
#mandatoryConfigurationPage .configuration-panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 15px;
    padding: 13px 20px;
    border-bottom: 1px solid #e4ebeb;
    background: #f8fbfb;
    flex-shrink: 0;
}

#mandatoryConfigurationPage .configuration-heading {
    min-width: 0;
}

#mandatoryConfigurationPage .configuration-heading h4 {
    margin: 0 0 5px;
    color: #005151;
    font-size: 17px;
    font-weight: 600;
}

#mandatoryConfigurationPage .configuration-heading p {
    margin: 0;
    color: #718080;
    font-size: 12px;
}

/* Save button beside heading */
#mandatoryConfigurationPage .configuration-header-action {
    flex-shrink: 0;
}

#mandatoryConfigurationPage .save-configuration-button {
    min-width: 175px;
    height: 38px;
    padding: 6px 15px;
    border: none;
    border-radius: 5px;
    background: #087eae;
    color: #ffffff;
    font-size: 13px;
    font-weight: 600;
}

#mandatoryConfigurationPage .save-configuration-button:hover {
    background: #06688f;
    color: #ffffff;
}

/* IMPORTANT: Scrollable tab container */
#mandatoryConfigurationPage .configuration-scroll-area {
    display: block;
    flex: 1 1 0;
    min-height: 0;
    height: 0;
    width: 100%;
    padding: 12px 20px;
    overflow-y: scroll;
    overflow-x: hidden;
    scrollbar-width: thin;
    scrollbar-color: #829f9f #edf2f2;
}

#mandatoryConfigurationPage .configuration-scroll-area::-webkit-scrollbar {
    width: 9px;
    display: block;
}

#mandatoryConfigurationPage .configuration-scroll-area::-webkit-scrollbar-track {
    background: #edf2f2;
    border-radius: 5px;
}

#mandatoryConfigurationPage .configuration-scroll-area::-webkit-scrollbar-thumb {
    background: #829f9f;
    border-radius: 5px;
}

#mandatoryConfigurationPage .configuration-scroll-area::-webkit-scrollbar-thumb:hover {
    background: #005151;
}

/* Individual tab */
#mandatoryConfigurationPage .field-tab {
    display: block;
    width: 100%;
    margin-bottom: 15px;
    border: 1px solid #dce7e7;
    border-radius: 7px;
    background: #ffffff;
    overflow: visible;
}

/* Tab heading */
#mandatoryConfigurationPage .field-tab h5 {
    position: sticky;
    top: -12px;
    z-index: 2;
    margin: 0;
    padding: 11px 15px;
    background: #eaf3f3;
    border-bottom: 1px solid #d5e3e3;
    border-radius: 7px 7px 0 0;
    color: #005151;
    font-size: 14px;
    font-weight: 600;
}

/* Field row */
#mandatoryConfigurationPage .field-row {
    display: flex;
    align-items: center;
    margin: 0;
    padding: 13px 15px;
    border-bottom: 1px solid #edf1f1;
}

#mandatoryConfigurationPage .field-row:last-child {
    border-bottom: none;
}

#mandatoryConfigurationPage .field-row:hover {
    background: #f9fbfb;
}

/* Field name */
#mandatoryConfigurationPage .field-name {
    color: #303f3f;
    font-size: 13px;
    font-weight: 600;
}

#mandatoryConfigurationPage .field-meta {
    margin-top: 4px;
    color: #899696;
    font-size: 11px;
}

/* Radio choices */
#mandatoryConfigurationPage .mandatory-choice {
    display: flex;
    align-items: center;
    gap: 25px;
}

#mandatoryConfigurationPage .mandatory-choice label {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    margin: 0;
    color: #465555;
    font-size: 13px;
    font-weight: 500;
    cursor: pointer;
}

#mandatoryConfigurationPage .mandatory-choice input[type="radio"] {
    width: 16px;
    height: 16px;
    margin: 0;
    accent-color: #007878;
    cursor: pointer;
}

/* Responsive layout */
@media (max-width: 650px) {

    #mandatoryConfigurationPage {
        padding: 10px;
    }

    #mandatoryConfigurationPage .module-selection-panel {
        flex-direction: column;
        align-items: stretch;
        gap: 12px;
    }

    #mandatoryConfigurationPage .module-selection-button {
        width: 100%;
    }

    #mandatoryConfigurationPage .configuration-panel-header {
        align-items: flex-start;
        flex-direction: column;
    }

    #mandatoryConfigurationPage .configuration-header-action {
        width: 100%;
    }

    #mandatoryConfigurationPage .save-configuration-button {
        width: 100%;
    }

    #mandatoryConfigurationPage .field-row {
        gap: 12px;
    }

    #mandatoryConfigurationPage .mandatory-choice {
        gap: 12px;
        flex-wrap: wrap;
    }

    #mandatoryConfigurationPage .configuration-scroll-area {
        padding: 10px;
    }
}




/* Entire mandatory configuration page */
#mandatoryConfigurationPage {
    width: 100%;
    height: calc(100vh - 70px);
    min-height: 0;
    padding: 18px 22px;
    box-sizing: border-box;

    display: flex;
    flex-direction: column;

    /* Main page scrollbar */
    overflow-y: auto;
    overflow-x: hidden;

    background: #f5f8f8;
    font-family: Arial, sans-serif;

    scrollbar-width: thin;
    scrollbar-color: #829f9f #edf2f2;
}

#mandatoryConfigurationPage,
#mandatoryConfigurationPage *,
#mandatoryConfigurationPage *::before,
#mandatoryConfigurationPage *::after {
    box-sizing: border-box;
}

/* Main page scrollbar - Chrome, Edge */
#mandatoryConfigurationPage::-webkit-scrollbar {
    width: 9px;
}

#mandatoryConfigurationPage::-webkit-scrollbar-track {
    background: #edf2f2;
}

#mandatoryConfigurationPage::-webkit-scrollbar-thumb {
    background: #829f9f;
    border-radius: 5px;
}

#mandatoryConfigurationPage::-webkit-scrollbar-thumb:hover {
    background: #005151;
}

/* Configuration panel: allow its full content to expand */
#mandatoryConfigurationPage .configuration-panel {
    flex: 0 0 auto;
    min-height: auto;
    width: 100%;
    margin-top: 14px;

    display: flex;
    flex-direction: column;

    background: #ffffff;
    border: 1px solid #dce6e6;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

    overflow: visible;
}

/* Keep the configuration header visible in normal page flow */
#mandatoryConfigurationPage .configuration-panel-header {
    flex-shrink: 0;
}

/* Disable the inner scrollbar.
   The entire page will scroll instead. */
#mandatoryConfigurationPage .configuration-scroll-area {
    display: block;
    flex: 0 0 auto;
    min-height: auto;
    height: auto;
    width: 100%;

    padding: 12px 20px;

    overflow: visible;

    scrollbar-width: auto;
}

/* Keep each tab and its fields in normal document flow */
#mandatoryConfigurationPage .field-tab {
    display: block;
    width: 100%;
    margin-bottom: 15px;
    overflow: visible;
}

/* Remove sticky positioning so tab headings scroll with the page */
#mandatoryConfigurationPage .field-tab h5 {
    position: static;
}
</style>
<script>
function showConfigMessage(message, success) {

    var element = document.getElementById("configMessage");

    if (!element) {
        return;
    }

    element.className = success
        ? "config-message text-success"
        : "config-message text-danger";

    element.textContent = message;

}
</script>
</head>


<body>

<div id="mandatoryConfigurationPage">

    <!-- Page heading -->
    <h3 class="configuration-page-title">
        Mandatory Field Configuration
    </h3>

    <!-- Module selection row -->
    <div class="module-selection-panel">

        <div class="module-selection-input">

            <label for="moduleId">Select Module</label>

            <select id="moduleId"
                    name="moduleId"
                    class="form-control"
                    onchange="clearConfigMessage()">

                <option value="">Select Module</option>

                <c:forEach var="module" items="${modules}">
                    <option value="${module.moduleId}">
                        <c:out value="${module.moduleName}"/>
                    </option>
                </c:forEach>

            </select>

        </div>

        <div class="module-selection-button">

            <button type="button"
                    class="btn setup-button"
                    onclick="loadModuleConfiguration()">

                <i class="fa fa-cog"></i>
                Setup

            </button>

        </div>

    </div>

    <!-- Message -->
    <div id="configMessage" class="config-message"></div>

    <!-- Configuration panel -->
    <div id="configurationArea"
         class="configuration-panel"
         style="display:none;">

        <!-- Header and Save button in one row -->
        <div class="configuration-panel-header">

            <div class="configuration-heading">

                <h4>Configure Mandatory Fields</h4>

                <p>
                    Select whether each field is Mandatory or Non-Mandatory.
                </p>

            </div>

            <div class="configuration-header-action">

                <button type="button"
                        class="btn save-configuration-button"
                        onclick="saveConfiguration()">

                    <i class="fa fa-save"></i>
                    Save Configuration

                </button>

            </div>

        </div>

        <!-- Scrollable tab-wise fields -->
        <div id="tabsContainer"
             class="configuration-scroll-area">
        </div>

    </div>

</div>

</body>

</html>
