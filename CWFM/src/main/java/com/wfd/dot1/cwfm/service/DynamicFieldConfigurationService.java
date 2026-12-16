package com.wfd.dot1.cwfm.service;

import java.util.List;
import java.util.Map;

import com.wfd.dot1.cwfm.dto.FieldConfigurationDto;
import com.wfd.dot1.cwfm.dto.FieldDto;
import com.wfd.dot1.cwfm.dto.ModuleDto;
import com.wfd.dot1.cwfm.dto.ModuleSetupDto;
import com.wfd.dot1.cwfm.dto.SaveConfigurationRequest;
import com.wfd.dot1.cwfm.dto.TabDto;

public interface DynamicFieldConfigurationService {

	List<ModuleDto> getAllModules();

	List<TabDto> getTabsByModule(Integer moduleId);

	//List<ModuleSetupDto> getFieldsByModule(Integer moduleId);
	
	List<Map<String, Object>> getFieldsByModule(Integer moduleId);

	void createModule(ModuleSetupDto dto);

	void createTab(ModuleSetupDto dto);

	void createField(ModuleSetupDto dto);

	void mapFieldToTab(ModuleSetupDto dto);

	List<FieldConfigurationDto> getModuleFieldConfiguration(Integer moduleId);

	void saveModuleConfiguration(SaveConfigurationRequest request, String updatedBy);

	Map<String, String> validateFields(Integer moduleId, Map<String, String> values);
	
	List<FieldDto> getAllFields();

	List<ModuleSetupDto> getAllTabs();

	List<FieldConfigurationDto> getModuleFieldConfigurationByCode(String moduleCode);
}
