package avicit.form.agentmarket.dto;

import lombok.Data;

import java.util.List;

/** 可由超市应用维护人员配置的容量与提示选项。 */
@Data
public class MarketToolSettings {
    private Boolean monitorEnabled;
    private List<String> capacityModels;
    private Integer capacitySlots;
    private Boolean noticeEnabled;
}
