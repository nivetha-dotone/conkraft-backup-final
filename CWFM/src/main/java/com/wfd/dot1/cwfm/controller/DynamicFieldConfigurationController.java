package com.wfd.dot1.cwfm.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.wfd.dot1.cwfm.dto.FieldConfigurationDto;
import com.wfd.dot1.cwfm.dto.FieldValidationRequest;
import com.wfd.dot1.cwfm.dto.ModuleSetupDto;
import com.wfd.dot1.cwfm.dto.SaveConfigurationRequest;
import com.wfd.dot1.cwfm.service.BillVerificationService;
import com.wfd.dot1.cwfm.service.DynamicFieldConfigurationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/dynamicFieldConfiguration")
public class DynamicFieldConfigurationController {

	 
	 @Autowired
	 DynamicFieldConfigurationService service;

	 @GetMapping("/getAllFields")
	 @ResponseBody
	 public ResponseEntity<?> getAllFields() {
	     return ResponseEntity.ok(service.getAllFields());
	 }

	 @GetMapping("/moduleSetup")
	 public String moduleSetupPage(Model model) {

	     try {
	         // Load existing modules
	         model.addAttribute("modules", service.getAllModules());

	         // Load existing tabs
	         model.addAttribute("tabs", service.getAllTabs());

	         // Load existing field definitions
	         model.addAttribute("fields", service.getAllFields());

	         return "dynamicMandatorySetup/dynamicFieldSetup";

	     } catch (Exception e) {

	         e.printStackTrace();

	         model.addAttribute("modules", List.of());
	         model.addAttribute("tabs", List.of());
	         model.addAttribute("fields", List.of());

	         model.addAttribute(
	             "setupError",
	             "Unable to load Module, Tab and Field master data."
	         );

	         return "dynamicMandatorySetup/dynamicFieldSetup";
	     }
	 }

	 @GetMapping("/mandatoryConfiguration")
	 public String mandatoryConfigurationPage(Model model) {

	     try {

	         model.addAttribute("modules", service.getAllModules());

	     } catch (Exception e) {

	         e.printStackTrace();

	         model.addAttribute("modules", List.of());

	         model.addAttribute(
	             "setupError",
	             "Unable to load existing modules."
	         );
	     }

	     return "dynamicMandatorySetup/mandatoryFieldConfiguration";
	 }

	    @PostMapping("/saveModule")
	    @ResponseBody
	    public ResponseEntity<?> saveModule(
	            @RequestBody ModuleSetupDto dto) {

	        service.createModule(dto);

	        return ResponseEntity.ok(
	                Map.of("success", true,
	                       "message", "Module created successfully."));
	    }

	    @PostMapping("/saveTab")
	    @ResponseBody
	    public ResponseEntity<?> saveTab(
	            @RequestBody ModuleSetupDto dto) {

	        service.createTab(dto);

	        return ResponseEntity.ok(
	                Map.of("success", true,
	                       "message", "Tab created successfully."));
	    }

	    @PostMapping("/saveField")
	    @ResponseBody
	    public ResponseEntity<?> saveField(
	            @RequestBody ModuleSetupDto dto) {

	        service.createField(dto);

	        return ResponseEntity.ok(
	                Map.of("success", true,
	                       "message", "Field created successfully."));
	    }

	    @PostMapping("/mapField")
	    @ResponseBody
	    public ResponseEntity<?> mapField(
	            @RequestBody ModuleSetupDto dto) {

	        service.mapFieldToTab(dto);

	        return ResponseEntity.ok(
	                Map.of("success", true,
	                       "message", "Field mapped successfully."));
	    }

	    @GetMapping("/getConfiguration/{moduleId}")
	    @ResponseBody
	    public ResponseEntity<?> getConfiguration(
	            @PathVariable Integer moduleId) {

	        List<FieldConfigurationDto> fields =
	                service.getModuleFieldConfiguration(moduleId);

	        return ResponseEntity.ok(fields);
	    }

	    @PostMapping("/saveConfiguration")
	    @ResponseBody
	    public ResponseEntity<?> saveConfiguration(
	            @RequestBody SaveConfigurationRequest request,
	            HttpServletRequest httpRequest) {

	        HttpSession session = httpRequest.getSession(false);

	        if (session == null || session.getAttribute("loginuser") == null) {
	            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
	                    .body(Map.of("success", false,
	                            "message", "Session expired. Please log in again."));
	        }

	        /*
	         * Existing CWFM session object is MasterUser.
	         * Replace the cast/import below with your actual MasterUser package.
	         */
	        Object loginUser = session.getAttribute("loginuser");

	        String updatedBy = "SYSTEM";

	        if (loginUser instanceof com.wfd.dot1.cwfm.pojo.MasterUser masterUser) {
	            updatedBy = masterUser.getUserAccount();
	        }

	        service.saveModuleConfiguration(request, updatedBy);

	        return ResponseEntity.ok(
	                Map.of("success", true,
	                       "message", "Field configuration saved successfully."));
	    }

	    @PostMapping("/validate")
	    @ResponseBody
	    public ResponseEntity<?> validate(
	            @RequestBody FieldValidationRequest request) {

	        Map<String, String> errors = service.validateFields(
	                request.getModuleId(), request.getValues());

	        return ResponseEntity.ok(
	                Map.of("valid", errors.isEmpty(),
	                       "errors", errors));
	    }

	    @ExceptionHandler(IllegalArgumentException.class)
	    @ResponseBody
	    public ResponseEntity<?> handleBadRequest(
	            IllegalArgumentException ex) {

	        return ResponseEntity.badRequest().body(
	                Map.of("success", false,
	                       "message", ex.getMessage()));
	    }

	    @ExceptionHandler(Exception.class)
	    @ResponseBody
	    public ResponseEntity<?> handleServerError(Exception ex) {

	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
	                Map.of("success", false,
	                       "message", "Unable to process the request."));
	    }
	    @GetMapping("/getConfigurationByModuleCode/{moduleCode}")
	    @ResponseBody
	    public ResponseEntity<?> getConfigurationByModuleCode(
	            @PathVariable String moduleCode) {

	        if (moduleCode == null || moduleCode.trim().isEmpty()) {
	            return ResponseEntity.badRequest()
	                    .body(Map.of(
	                            "success", false,
	                            "message", "Module code is required."
	                    ));
	        }

	        List<FieldConfigurationDto> fields =
	                service.getModuleFieldConfigurationByCode(moduleCode.trim());

	        return ResponseEntity.ok(fields);
	    }
	    
	    @GetMapping("/getFieldsByModule/{moduleId}")
	    @ResponseBody
	    public ResponseEntity<?> getFieldsByModule(
	            @PathVariable Integer moduleId) {

	        if (moduleId == null || moduleId <= 0) {
	            return ResponseEntity.badRequest().body(
	                Map.of(
	                    "success", false,
	                    "message", "Please select a valid module."
	                )
	            );
	        }

	        List<Map<String, Object>> fields =
	                service.getFieldsByModule(moduleId);

	        return ResponseEntity.ok(fields);
	    }
}
