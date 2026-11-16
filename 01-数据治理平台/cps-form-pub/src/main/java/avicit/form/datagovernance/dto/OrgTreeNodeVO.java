package avicit.form.datagovernance.dto;

import java.util.List;

/**
 * 组织树节点 VO
 */
public class OrgTreeNodeVO {

    private String orgCode;
    private String orgName;
    private String orgType;
    private String orgTypeLabel;
    private String orgPath;
    private List<OrgTreeNodeVO> children;

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public String getOrgType() { return orgType; }
    public void setOrgType(String orgType) { this.orgType = orgType; }
    public String getOrgTypeLabel() { return orgTypeLabel; }
    public void setOrgTypeLabel(String orgTypeLabel) { this.orgTypeLabel = orgTypeLabel; }
    public String getOrgPath() { return orgPath; }
    public void setOrgPath(String orgPath) { this.orgPath = orgPath; }
    public List<OrgTreeNodeVO> getChildren() { return children; }
    public void setChildren(List<OrgTreeNodeVO> children) { this.children = children; }
}
