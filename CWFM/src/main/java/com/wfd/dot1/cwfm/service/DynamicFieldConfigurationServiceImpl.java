package com.wfd.dot1.cwfm.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.wfd.dot1.cwfm.dao.BillVerificationDao;
import com.wfd.dot1.cwfm.dao.DynamicFieldConfigurationDao;
import com.wfd.dot1.cwfm.dto.FieldConfigurationDto;
import com.wfd.dot1.cwfm.dto.FieldDto;
import com.wfd.dot1.cwfm.dto.ModuleDto;
import com.wfd.dot1.cwfm.dto.ModuleSetupDto;
import com.wfd.dot1.cwfm.dto.SaveConfigurationRequest;
import com.wfd.dot1.cwfm.dto.TabDto;


@Service
public class DynamicFieldConfigurationServiceImpl implements DynamicFieldConfigurationService {


	@Autowired
	DynamicFieldConfigurationDao dao;

	@Override
	public List<ModuleDto> getAllModules() {
		return dao.getAllModules();
	}

	@Override
	public List<TabDto> getTabsByModule(Integer moduleId) {
		requirePositiveId(moduleId, "Module");
		return dao.getTabsByModule(moduleId);
	}

	@Override
	public List<Map<String, Object>> getFieldsByModule(Integer moduleId) {

	    if (moduleId == null || moduleId <= 0) {
	        throw new IllegalArgumentException("Invalid module selected.");
	    }

	    return dao.getFieldsByModule(moduleId);
	}

	@Override
	@Transactional
	public void createModule(ModuleSetupDto dto) {

		if (dto == null || !StringUtils.hasText(dto.getModuleCode()) || !StringUtils.hasText(dto.getModuleName())) {
			throw new IllegalArgumentException("Module code and module name are required.");
		}

		if (!dto.getModuleCode().matches("[A-Za-z0-9_-]{2,50}")) {
			throw new IllegalArgumentException("Module code can contain only letters, numbers, _ and -.");
		}

		dao.insertModule(dto);
	}

	@Override
	@Transactional
	public void createTab(ModuleSetupDto dto) {

		if (dto == null || dto.getModuleId() == null || !StringUtils.hasText(dto.getTabCode())
				|| !StringUtils.hasText(dto.getTabName())) {
			throw new IllegalArgumentException("Module, tab code and tab name are required.");
		}

		if (!dto.getTabCode().matches("[A-Za-z0-9_-]{2,50}")) {
			throw new IllegalArgumentException("Invalid tab code.");
		}

		dao.insertTab(dto);
	}

	@Override
	@Transactional
	public void createField(ModuleSetupDto dto) {

		if (dto == null || !StringUtils.hasText(dto.getFieldCode())|| dto.getModuleId() == null
		        || dto.getModuleId() <= 0  || !StringUtils.hasText(dto.getFieldName())
				|| !StringUtils.hasText(dto.getHtmlElementId()) || !StringUtils.hasText(dto.getInputType())) {
			throw new IllegalArgumentException("Module,Field code, name, HTML element ID and input type are required.");
		}

		if (!dto.getFieldCode().matches("[A-Za-z0-9_-]{2,100}")) {
			throw new IllegalArgumentException("Invalid field code.");
		}

		if (!dto.getHtmlElementId().matches("[A-Za-z][A-Za-z0-9_:-]{0,149}")) {
			throw new IllegalArgumentException("Invalid HTML element ID.");
		}

		Set<String> allowedTypes = Set.of("TEXT", "NUMBER", "DATE", "EMAIL", "SELECT", "RADIO", "CHECKBOX", "FILE");

		String inputType = dto.getInputType().toUpperCase();

		if (!allowedTypes.contains(inputType)) {
			throw new IllegalArgumentException("Unsupported field type.");
		}

		if (StringUtils.hasText(dto.getRegexPattern())) {
			try {
				Pattern.compile(dto.getRegexPattern());
			} catch (PatternSyntaxException ex) {
				throw new IllegalArgumentException("Invalid Regex pattern: " + ex.getDescription());
			}
		}

		if (dto.getMaxLength() != null && (dto.getMaxLength() < 1 || dto.getMaxLength() > 10000)) {
			throw new IllegalArgumentException("Maximum length must be between 1 and 10000.");
		}

		   // Duplicate active FIELD_CODE check for selected MODULE_ID.
	    boolean duplicateExists = dao.existsActiveFieldCode(
	            dto.getModuleId(),
	            dto.getFieldCode()
	    );

	    if (duplicateExists) {
	        throw new IllegalArgumentException(
	                "Duplicate field code is not allowed for the selected module."
	        );
	    }

	    dto.setInputType(inputType);

	    // Insert only when validation and duplicate checks pass.
	    dao.insertField(dto);
	}

	@Override
	@Transactional
	public void mapFieldToTab(ModuleSetupDto dto) {

		if (dto == null || dto.getModuleId() == null || dto.getTabId() == null || dto.getFieldId() == null) {
			throw new IllegalArgumentException("Module, tab and field are required.");
		}

		dao.mapFieldToTab(dto);
	}

	@Override
	public List<FieldConfigurationDto> getModuleFieldConfiguration(Integer moduleId) {

		requirePositiveId(moduleId, "Module");
		return dao.getModuleFieldConfiguration(moduleId);
	}

	@Override
	@Transactional
	public void saveModuleConfiguration(SaveConfigurationRequest request, String updatedBy) {

		if (request == null || request.getModuleId() == null || request.getFields() == null
				|| request.getFields().isEmpty()) {
			throw new IllegalArgumentException("Module and field configurations are required.");
		}

		requirePositiveId(request.getModuleId(), "Module");

		Set<Integer> fieldIds = new HashSet<>();

		for (SaveConfigurationRequest.FieldConfigurationItem item : request.getFields()) {

			if (item.getFieldId() == null || item.getMandatory() == null) {
				throw new IllegalArgumentException("Every field must have a Mandatory/Non-Mandatory selection.");
			}

			if (!fieldIds.add(item.getFieldId())) {
				throw new IllegalArgumentException("Duplicate field configuration received.");
			}
		}

		List<FieldConfigurationDto> mappedFields = dao.getModuleFieldConfiguration(request.getModuleId());

		Set<Integer> mappedIds = new HashSet<>();

		for (FieldConfigurationDto field : mappedFields) {
			mappedIds.add(field.getFieldId());
		}

		if (mappedIds.isEmpty()) {
			throw new IllegalArgumentException("No active fields are configured for this module.");
		}

		if (!mappedIds.equals(fieldIds)) {
			throw new IllegalArgumentException(
					"Submitted fields do not match the module's configured fields. Refresh and try again.");
		}

		String auditUser = StringUtils.hasText(updatedBy) ? updatedBy : "SYSTEM";

		for (SaveConfigurationRequest.FieldConfigurationItem item : request.getFields()) {

			dao.saveFieldConfiguration(request.getModuleId(), item.getFieldId(), item.getMandatory(), auditUser);
		}
	}

	@Override
	public Map<String, String> validateFields(Integer moduleId, Map<String, String> values) {

		requirePositiveId(moduleId, "Module");

		if (values == null) {
			values = Map.of();
		}

		List<FieldConfigurationDto> fields = dao.getModuleFieldConfiguration(moduleId);

		if (fields.isEmpty()) {
			throw new IllegalArgumentException("No field configuration is available for this module.");
		}

		Map<String, String> errors = new HashMap<>();

		for (FieldConfigurationDto field : fields) {

			String fieldCode = field.getFieldCode();
			String value = values.get(fieldCode);

			if (value == null) {
				value = "";
			}

			value = value.trim();

			if (Boolean.TRUE.equals(field.getMandatory()) && value.isEmpty()
					&& !"FILE".equalsIgnoreCase(field.getInputType())) {

				errors.put(fieldCode, field.getFieldName() + " is required.");

				continue;
			}

			/*
			 * Mandatory and Regex are independent. Empty non-mandatory fields are allowed.
			 * Any non-empty value must match its Regex.
			 */
			if (!value.isEmpty() && StringUtils.hasText(field.getRegexPattern())) {

				try {
					if (!Pattern.matches(field.getRegexPattern(), value)) {
						errors.put(fieldCode,
								StringUtils.hasText(field.getRegexErrorMessage()) ? field.getRegexErrorMessage()
										: "Invalid " + field.getFieldName() + ".");
					}
				} catch (PatternSyntaxException ex) {
					throw new IllegalStateException("Invalid Regex configured for field " + fieldCode);
				}
			}

			if (!value.isEmpty() && field.getMaxLength() != null && value.length() > field.getMaxLength()) {

				errors.put(fieldCode, field.getFieldName() + " cannot exceed " + field.getMaxLength() + " characters.");
			}
		}

		return errors;
	}

	private void requirePositiveId(Integer id, String name) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("Valid " + name + " is required.");
		}
	}
	
	@Override
	public List<FieldDto> getAllFields() {
	    return dao.getAllFields();
	}
	
	@Override
	public List<ModuleSetupDto> getAllTabs() {
	    return dao.getAllTabs();
	}
	
	@Override
	public List<FieldConfigurationDto> getModuleFieldConfigurationByCode(
	        String moduleCode) {

	    if (moduleCode == null || moduleCode.trim().isEmpty()) {
	        throw new IllegalArgumentException("Module code is required.");
	    }

	    return dao.getModuleFieldConfigurationByCode(moduleCode.trim());
	}
}
