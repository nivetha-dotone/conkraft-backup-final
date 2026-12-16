package com.wfd.dot1.cwfm.dto;

public class FieldDto {
	
	    private Integer fieldId;
	    private Integer moduleId;
	    private String fieldCode;
	    private String fieldName;
	    private String htmlElementId;
	    private String inputType;
	    private String regexPattern;
	    private String regexErrorMessage;
	    private Integer maxLength;

	    public Integer getModuleId() {
			return moduleId;
		}

		public void setModuleId(Integer moduleId) {
			this.moduleId = moduleId;
		}

		public Integer getFieldId() {
	        return fieldId;
	    }

	    public void setFieldId(Integer fieldId) {
	        this.fieldId = fieldId;
	    }

	    public String getFieldCode() {
	        return fieldCode;
	    }

	    public void setFieldCode(String fieldCode) {
	        this.fieldCode = fieldCode;
	    }

	    public String getFieldName() {
	        return fieldName;
	    }

	    public void setFieldName(String fieldName) {
	        this.fieldName = fieldName;
	    }

	    public String getHtmlElementId() {
	        return htmlElementId;
	    }

	    public void setHtmlElementId(String htmlElementId) {
	        this.htmlElementId = htmlElementId;
	    }

	    public String getInputType() {
	        return inputType;
	    }

	    public void setInputType(String inputType) {
	        this.inputType = inputType;
	    }

	    public String getRegexPattern() {
	        return regexPattern;
	    }

	    public void setRegexPattern(String regexPattern) {
	        this.regexPattern = regexPattern;
	    }

	    public String getRegexErrorMessage() {
	        return regexErrorMessage;
	    }

	    public void setRegexErrorMessage(String regexErrorMessage) {
	        this.regexErrorMessage = regexErrorMessage;
	    }

	    public Integer getMaxLength() {
	        return maxLength;
	    }

	    public void setMaxLength(Integer maxLength) {
	        this.maxLength = maxLength;
	    }
}
