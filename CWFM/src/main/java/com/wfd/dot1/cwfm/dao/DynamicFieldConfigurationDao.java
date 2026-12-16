package com.wfd.dot1.cwfm.dao;

import java.util.List;
import java.util.Map;

import com.wfd.dot1.cwfm.dto.FieldConfigurationDto;
import com.wfd.dot1.cwfm.dto.FieldDto;
import com.wfd.dot1.cwfm.dto.ModuleDto;
import com.wfd.dot1.cwfm.dto.ModuleSetupDto;
import com.wfd.dot1.cwfm.dto.TabDto;

public interface DynamicFieldConfigurationDao {

	List<ModuleDto> getAllModules();

	List<TabDto> getTabsByModule(Integer moduleId);

	List<Map<String, Object>> getFieldsByModule(Integer moduleId);

	void insertModule(ModuleSetupDto dto);

	void insertTab(ModuleSetupDto dto);

	void insertField(ModuleSetupDto dto);

	void mapFieldToTab(ModuleSetupDto dto);

	List<FieldConfigurationDto> getModuleFieldConfiguration(Integer moduleId);

	void saveFieldConfiguration(Integer moduleId, Integer fieldId, Boolean mandatory, String updatedBy);
	
	List<FieldDto> getAllFields();

	List<ModuleSetupDto> getAllTabs();

	List<FieldConfigurationDto> getModuleFieldConfigurationByCode(String moduleCode);

	boolean existsActiveFieldCode(Integer moduleId, String fieldCode);
}
