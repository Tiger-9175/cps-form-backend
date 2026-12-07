package avicit.form.agentmarket.supermarket.service;

import avicit.form.agentmarket.supermarket.config.AgentMarketProperties.MarketItem;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** 从 LCQD 读取超市目录，门户展示和启动校验共用已发布记录。 */
@Repository
@DS("lcqd")
public class AgentMarketCatalog {
    private static final String QUERY = "SELECT AGENT_CODE, AGENT_NAME, CATEGORY, DESCRIPTION, AGENT_URL, "
            + "MARKET_CLIENT_ID, MARKET_PROFILE FROM DG_AGENT "
            + "WHERE ACCESS_MODE = 'MARKET_TOOL' AND STATUS = 'PUBLISHED'";

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public AgentMarketCatalog(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public List<MarketItem> listPublished() {
        return jdbc.query(QUERY + " ORDER BY AGENT_CODE", this::read);
    }

    /** 启动时查询当前发布状态，使下架对已经打开的目录页同样生效。 */
    public MarketItem findPublished(String code) {
        List<MarketItem> matches = jdbc.query(QUERY + " AND AGENT_CODE = ?", this::read, code);
        return matches.size() == 1 ? matches.get(0) : null;
    }

    private MarketItem read(ResultSet rs, int rowNum) throws SQLException {
        String code = rs.getString("AGENT_CODE");
        String profile = rs.getString("MARKET_PROFILE");
        MarketItem item = new MarketItem();
        // 先加载平台维护的监控及网关参数，再以目录字段覆盖页面可维护的信息。
        if (profile != null) {
            try {
                item = json.readValue(profile, MarketItem.class);
            } catch (IOException e) {
                throw new SQLException("智能体 " + code + " 的运行参数无法读取", e);
            }
        }
        String clientId = rs.getString("MARKET_CLIENT_ID");
        item.setCode(code);
        item.setName(rs.getString("AGENT_NAME"));
        item.setCategory(rs.getString("CATEGORY"));
        item.setDescription(rs.getString("DESCRIPTION"));
        item.setEntryUrl(rs.getString("AGENT_URL"));
        // 客户端 ID 来自 CPS 身份服务登记，留空时关闭 OIDC 免密。
        item.setClientId(clientId);
        item.setAuthType(clientId == null ? "none" : "oidc");
        item.setSsoEnabled(clientId != null);
        item.setEnabled(true);
        return item;
    }
}
