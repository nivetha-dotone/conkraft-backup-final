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
<style>

/* =========================================
   DYNAMIC FIELD SETUP PAGE
========================================= */

#dynamicFieldSetupPage {
    width: 100%;
    max-width: 100%;
    height: calc(100vh - 65px);
    margin: 0;
    padding: 12px 18px;
    box-sizing: border-box;

    overflow-y: auto;
    overflow-x: hidden;
}

#dynamicFieldSetupPage *,
#dynamicFieldSetupPage *::before,
#dynamicFieldSetupPage *::after {
    box-sizing: border-box;
}

/* Page heading */

#dynamicFieldSetupPage .setup-page-title {
    margin: 0 0 12px 0;
    padding-bottom: 10px;
    border-bottom: 1px solid #ddd;
    font-size: 21px;
    font-weight: 500;
    color: #333;
}

/* =========================================
   EACH SECTION OCCUPIES ONE FULL ROW
========================================= */

#dynamicFieldSetupPage .setup-card {
    width: 100%;
    margin: 0 0 14px 0 !important;

    border: 1px solid #d5dddd;
    border-radius: 6px;
    background: #fff;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.07);
}

/* Section heading */

#dynamicFieldSetupPage .setup-card-header {
    padding: 9px 15px;
    background: #f4f8f8;
    border-bottom: 1px solid #ddd;
}

#dynamicFieldSetupPage .setup-card-header h4 {
    margin: 0;
    color: #005151;
    font-size: 16px;
    font-weight: 600;
}

/* Section body */

#dynamicFieldSetupPage .setup-card-body {
    padding: 14px 16px;
}

/* =========================================
   TWO-COLUMN FIELD LAYOUT INSIDE EACH SECTION
========================================= */

#dynamicFieldSetupPage .setup-fields-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    column-gap: 30px;
    row-gap: 12px;
    width: 100%;
}

/* Each field: label on left, input on right */

#dynamicFieldSetupPage .setup-form-row {
    display: grid;
    grid-template-columns: 145px minmax(0, 1fr);
    align-items: center;
    column-gap: 12px;
    min-width: 0;
    margin: 0;
}

#dynamicFieldSetupPage .setup-form-row label {
    margin: 0;
    font-size: 13px;
    font-weight: 600;
    color: #333;
}

#dynamicFieldSetupPage .setup-form-row .form-control {
    width: 100%;
    min-width: 0;
    height: 35px;
    padding: 5px 9px;
    font-size: 13px;
    border-radius: 4px;
}

/* =========================================
   MESSAGE AND SAVE BUTTON
========================================= */

#dynamicFieldSetupPage .setup-message {
    display: none;
    margin: 12px 0 8px;
    padding: 8px 12px;
    border: 1px solid transparent;
    border-radius: 4px;
    font-size: 13px;
}

#dynamicFieldSetupPage .setup-message.success {
    display: block;
    color: #155724;
    background-color: #d4edda;
    border-color: #c3e6cb;
}

#dynamicFieldSetupPage .setup-message.error {
    display: block;
    color: #721c24;
    background-color: #f8d7da;
    border-color: #f5c6cb;
}

#dynamicFieldSetupPage .setup-save-button {
    display: inline-block;
    margin-top: 5px;
    padding: 7px 20px;
    border: none;
    border-radius: 20px;
    background-color: #087eae;
    color: #fff;
    font-size: 13px;
    cursor: pointer;
}

#dynamicFieldSetupPage .setup-save-button:hover {
    background-color: #005f85;
}

#dynamicFieldSetupPage .setup-save-button:disabled {
    opacity: 0.65;
    cursor: not-allowed;
}

/* =========================================
   RESPONSIVE LAYOUT
========================================= */

@media screen and (max-width: 900px) {

    #dynamicFieldSetupPage {
        height: calc(100vh - 65px);
        overflow-y: auto;
    }

    #dynamicFieldSetupPage .setup-fields-grid {
        grid-template-columns: 1fr;
    }
}

@media screen and (max-width: 550px) {

    #dynamicFieldSetupPage {
        padding: 8px;
    }

    #dynamicFieldSetupPage .setup-form-row {
        grid-template-columns: 1fr;
        row-gap: 5px;
    }

    #dynamicFieldSetupPage .setup-form-row label {
        margin-bottom: 2px;
    }
}


</style>
</head>

<body>

<div id="dynamicFieldSetupPage">

    <h3 class="setup-page-title">Module/Tab/Field Setup</h3>

    <!-- =====================================
         SECTION 1: CREATE MODULE
    ====================================== -->

    <div class="card setup-card">

        <div class="setup-card-header">
            <h4>Create Module</h4>
        </div>

        <div class="card-body setup-card-body">

            <div class="setup-fields-grid">

                <div class="setup-form-row">
                    <label for="moduleCode">Module Code</label>
                    <input type="text" id="moduleCode"
                           class="form-control" maxlength="50"
                           placeholder="Enter Module Code">
                </div>

                <div class="setup-form-row">
                    <label for="moduleName">Module Name</label>
                    <input type="text" id="moduleName"
                           class="form-control" maxlength="100"
                           placeholder="Enter Module Name">
                </div>

            </div>

            <div id="moduleMessage" class="setup-message"></div>

            <button type="button"
                    class="btn btn-primary setup-save-button"
                    onclick="saveModule()">
                Save Module
            </button>

        </div>
    </div>


    <!-- =====================================
         SECTION 2: CREATE TAB
    ====================================== -->

    <div class="card setup-card">

        <div class="setup-card-header">
            <h4>Create Tab</h4>
        </div>

        <div class="card-body setup-card-body">

            <div class="setup-fields-grid">

                <div class="setup-form-row">
                    <label for="tabModuleId">Select Module</label>
                    <select id="tabModuleId" class="form-control">
                        <option value="">Select Module</option>
                        <c:forEach var="module" items="${modules}">
                            <option value="${module.moduleId}">
                                <c:out value="${module.moduleName}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div class="setup-form-row">
                    <label for="tabCode">Tab Code</label>
                    <input type="text" id="tabCode"
                           class="form-control" maxlength="50"
                           placeholder="Enter Tab Code">
                </div>

                <div class="setup-form-row">
                    <label for="tabName">Tab Name</label>
                    <input type="text" id="tabName"
                           class="form-control" maxlength="100"
                           placeholder="Enter Tab Name">
                </div>

                <div class="setup-form-row">
                    <label for="tabOrder">Tab Order</label>
                    <input type="number" id="tabOrder"
                           class="form-control" min="1" step="1"
                           placeholder="Enter Tab Order">
                </div>

            </div>

            <div id="tabMessage" class="setup-message"></div>

            <button type="button"
                    class="btn btn-primary setup-save-button"
                    onclick="saveTab()">
                Save Tab
            </button>

        </div>
    </div>


    <!-- =====================================
         SECTION 3: CREATE FIELD DEFINITION
    ====================================== -->

    <div class="card setup-card">

        <div class="setup-card-header">
            <h4>Create Field Definition</h4>
        </div>

        <div class="card-body setup-card-body">

            <div class="setup-fields-grid">

           <div class="setup-form-row">
                    <label for="fieldModuleId">Select Module</label>
                    <select id="fieldModuleId" class="form-control">
                        <option value="">Select Module</option>
                        <c:forEach var="module" items="${modules}">
                            <option value="${module.moduleId}">
                                <c:out value="${module.moduleName}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>
                
                <div class="setup-form-row">
                    <label for="fieldCode">Field Code</label>
                    <input type="text" id="fieldCode"
                           class="form-control" maxlength="100"
                           placeholder="Enter Field Code">
                </div>

                <div class="setup-form-row">
                    <label for="fieldName">Field Name</label>
                    <input type="text" id="fieldName"
                           class="form-control" maxlength="150"
                           placeholder="Enter Field Name">
                </div>

                <div class="setup-form-row">
                    <label for="htmlElementId">HTML Element ID</label>
                    <input type="text" id="htmlElementId"
                           class="form-control" maxlength="150"
                           placeholder="Enter HTML Element ID">
                </div>

                <div class="setup-form-row">
                    <label for="inputType">Input Type</label>
                    <select id="inputType" class="form-control">
                        <option value="">Select Input Type</option>
                        <option value="text">Text</option>
                        <option value="number">Number</option>
                        <option value="date">Date</option>
                        <option value="email">Email</option>
                        <option value="select">Select</option>
                        <option value="checkbox">Checkbox</option>
                        <option value="radio">Radio</option>
                        <option value="file">File</option>
                    </select>
                </div>

                <div class="setup-form-row">
                    <label for="regexPattern">Regex Pattern</label>
                    <input type="text" id="regexPattern"
                           class="form-control"
                           placeholder="Enter Regex Pattern">
                </div>

                <div class="setup-form-row">
                    <label for="regexErrorMessage">Regex Error Message</label>
                    <input type="text" id="regexErrorMessage"
                           class="form-control"
                           placeholder="Enter Regex Error Message">
                </div>

                <div class="setup-form-row">
                    <label for="maxLength">Maximum Length</label>
                    <input type="number" id="maxLength"
                           class="form-control" min="1" step="1"
                           placeholder="Enter Maximum Length">
                </div>

            </div>

            <div id="fieldMessage" class="setup-message"></div>

            <button type="button"
                    class="btn btn-primary setup-save-button"
                    onclick="saveField()">
                Save Field
            </button>

        </div>
    </div>


    <!-- =====================================
         SECTION 4: MAP FIELD TO MODULE TAB
    ====================================== -->

    <div class="card setup-card">

        <div class="setup-card-header">
            <h4>Map Field to Module Tab</h4>
        </div>

        <div class="card-body setup-card-body">
    <div class="setup-fields-grid">

        <!-- Select Module -->
        <div class="setup-form-row">
            <label for="mappingModuleId">Select Module</label>
            <select id="mappingModuleId"
                    class="form-control"
                    onchange="loadTabsForMapping()">

                <option value="">Select Module</option>

                <c:forEach var="module" items="${modules}">
                    <option value="${module.moduleId}">
                        <c:out value="${module.moduleName}"/>
                    </option>
                </c:forEach>

            </select>
        </div>

        <!-- Select Tab -->
        <div class="setup-form-row">
            <label for="mappingTabId">Select Tab</label>
            <select id="mappingTabId" class="form-control">
                <option value="">Select Tab</option>

                <c:forEach var="tab" items="${tabs}">
                    <option value="${tab.tabId}"
                            data-module-id="${tab.moduleId}">
                        <c:out value="${tab.tabName}"/>
                    </option>
                </c:forEach>

            </select>
        </div>

        <!-- Select Field: populated dynamically -->
        <div class="setup-form-row">
            <label for="mappingFieldId">Select Field</label>
            <select id="mappingFieldId" class="form-control">
                <option value="">Select Module First</option>
            </select>
        </div>

        <!-- Mapping Order -->
        <div class="setup-form-row">
            <label for="mappingOrder">Mapping Order</label>
            <input type="number"
                   id="mappingOrder"
                   class="form-control"
                   min="1"
                   step="1"
                   placeholder="Enter Mapping Order">
        </div>

    </div>

    <div id="mappingMessage" class="setup-message"></div>

    <button type="button"
            class="btn btn-primary setup-save-button"
            onclick="mapField()">
        Map Field
    </button>
</div>
    </div>

</div>


</body>
</html>
