package com.wfd.dot1.cwfm.dto;

public class TabDto {

	 private Integer tabId;
	    private Integer moduleId;
	    private String tabCode;
	    private String tabName;
	    private Integer displayOrder;

	    public Integer getTabId() {
	        return tabId;
	    }

	    public void setTabId(Integer tabId) {
	        this.tabId = tabId;
	    }

	    public Integer getModuleId() {
	        return moduleId;
	    }

	    public void setModuleId(Integer moduleId) {
	        this.moduleId = moduleId;
	    }

	    public String getTabCode() {
	        return tabCode;
	    }

	    public void setTabCode(String tabCode) {
	        this.tabCode = tabCode;
	    }

	    public String getTabName() {
	        return tabName;
	    }

	    public void setTabName(String tabName) {
	        this.tabName = tabName;
	    }

	    public Integer getDisplayOrder() {
	        return displayOrder;
	    }

	    public void setDisplayOrder(Integer displayOrder) {
	        this.displayOrder = displayOrder;
	    }
}
