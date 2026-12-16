package com.wfd.dot1.cwfm.dto;

import java.util.Map;

public class FieldValidationRequest {

	  private Integer moduleId;
	    private Map<String, String> values;

	    public Integer getModuleId() {
	        return moduleId;
	    }

	    public void setModuleId(Integer moduleId) {
	        this.moduleId = moduleId;
	    }

	    public Map<String, String> getValues() {
	        return values;
	    }

	    public void setValues(Map<String, String> values) {
	        this.values = values;
	    }
}
