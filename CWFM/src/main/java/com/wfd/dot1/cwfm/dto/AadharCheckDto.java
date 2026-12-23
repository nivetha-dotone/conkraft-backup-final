package com.wfd.dot1.cwfm.dto;

public class AadharCheckDto {

    private String status;
    private String gatepassType;
    public String getGatepassType() {
		return gatepassType;
	}

	public void setGatepassType(String gatepassType) {
		this.gatepassType = gatepassType;
	}

	private String gatePassIds;

    // getters & setters
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getGatePassIds() {
        return gatePassIds;
    }

    public void setGatePassIds(String gatePassIds) {
        this.gatePassIds = gatePassIds;
    }
}
