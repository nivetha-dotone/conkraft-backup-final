package com.wfd.dot1.cwfm.dto;

import java.util.List;

public class SaveConfigurationRequest {

	 private Integer moduleId;
	    private List<FieldConfigurationItem> fields;

	    public Integer getModuleId() {
	        return moduleId;
	    }

	    public void setModuleId(Integer moduleId) {
	        this.moduleId = moduleId;
	    }

	    public List<FieldConfigurationItem> getFields() {
	        return fields;
	    }

	    public void setFields(List<FieldConfigurationItem> fields) {
	        this.fields = fields;
	    }

	    public static class FieldConfigurationItem {

	        private Integer fieldId;
	        private Boolean mandatory;

	        public Integer getFieldId() {
	            return fieldId;
	        }

	        public void setFieldId(Integer fieldId) {
	            this.fieldId = fieldId;
	        }

	        public Boolean getMandatory() {
	            return mandatory;
	        }

	        public void setMandatory(Boolean mandatory) {
	            this.mandatory = mandatory;
	        }
	    }
}
