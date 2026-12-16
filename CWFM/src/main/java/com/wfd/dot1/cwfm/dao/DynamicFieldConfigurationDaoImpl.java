package com.wfd.dot1.cwfm.dao;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import com.wfd.dot1.cwfm.dto.FieldConfigurationDto;
import com.wfd.dot1.cwfm.dto.FieldDto;
import com.wfd.dot1.cwfm.dto.ModuleDto;
import com.wfd.dot1.cwfm.dto.ModuleSetupDto;
import com.wfd.dot1.cwfm.dto.TabDto;

@Repository
public class DynamicFieldConfigurationDaoImpl implements DynamicFieldConfigurationDao {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final RowMapper<ModuleDto> moduleMapper = (rs, rowNum) -> {
		ModuleDto dto = new ModuleDto();
		dto.setModuleId(rs.getInt("MODULE_ID"));
		dto.setModuleCode(rs.getString("MODULE_CODE"));
		dto.setModuleName(rs.getString("MODULE_NAME"));
		return dto;
	};

	private final RowMapper<TabDto> tabMapper = (rs, rowNum) -> {
		TabDto dto = new TabDto();
		dto.setTabId(rs.getInt("TAB_ID"));
		dto.setModuleId(rs.getInt("MODULE_ID"));
		dto.setTabCode(rs.getString("TAB_CODE"));
		dto.setTabName(rs.getString("TAB_NAME"));
		dto.setDisplayOrder(rs.getInt("DISPLAY_ORDER"));
		return dto;
	};

	@Override
	public List<ModuleDto> getAllModules() {

		String sql = """
				SELECT MODULE_ID, MODULE_CODE, MODULE_NAME
				FROM dbo.CMS_MODULE_MASTER
				WHERE IS_ACTIVE = 1
				ORDER BY MODULE_NAME
				""";

		return jdbcTemplate.query(sql, moduleMapper);
	}

	@Override
	public List<TabDto> getTabsByModule(Integer moduleId) {

		String sql = """
				SELECT TAB_ID, MODULE_ID, TAB_CODE, TAB_NAME, DISPLAY_ORDER
				FROM dbo.CMS_MODULE_TAB_MASTER
				WHERE MODULE_ID = ?
				  AND IS_ACTIVE = 1
				ORDER BY DISPLAY_ORDER, TAB_NAME
				""";

		return jdbcTemplate.query(sql, tabMapper, moduleId);
	}

	@Override
	public List<Map<String, Object>> getFieldsByModule(Integer moduleId) {

	    String sql = """
	       SELECT
    FIELD_ID AS fieldId,
    MODULE_ID AS moduleId,
    FIELD_CODE AS fieldCode,
    FIELD_NAME AS fieldName,
    HTML_ELEMENT_ID AS htmlElementId,
    INPUT_TYPE AS inputType,
    REGEX_PATTERN AS regexPattern,
    REGEX_ERROR_MESSAGE AS validationMessage,
    MAX_LENGTH AS maxLength
FROM dbo.CMS_FIELD_MASTER
WHERE MODULE_ID = ?
  AND IS_ACTIVE = 1
ORDER BY FIELD_NAME
	        """;

	    return jdbcTemplate.queryForList(sql, moduleId);
	}

	@Override
	public void insertModule(ModuleSetupDto dto) {

		String sql = """
				INSERT INTO dbo.CMS_MODULE_MASTER
				    (MODULE_CODE, MODULE_NAME, CREATED_BY)
				VALUES (?, ?, ?)
				""";

		jdbcTemplate.update(sql, dto.getModuleCode().trim().toUpperCase(), dto.getModuleName().trim(), "ADMIN");
	}

	@Override
	public void insertTab(ModuleSetupDto dto) {

		String sql = """
				INSERT INTO dbo.CMS_MODULE_TAB_MASTER
				    (MODULE_ID, TAB_CODE, TAB_NAME, DISPLAY_ORDER)
				VALUES (?, ?, ?, ?)
				""";

		jdbcTemplate.update(sql, dto.getModuleId(), dto.getTabCode().trim().toUpperCase(), dto.getTabName().trim(),
				dto.getDisplayOrder() == null ? 1 : dto.getDisplayOrder());
	}

	@Override
	public void insertField(ModuleSetupDto dto) {

		String sql = """
				INSERT INTO dbo.CMS_FIELD_MASTER
				    (FIELD_CODE, FIELD_NAME, HTML_ELEMENT_ID,
				     INPUT_TYPE, REGEX_PATTERN, REGEX_ERROR_MESSAGE, MAX_LENGTH,MODULE_ID)
				VALUES (?, ?, ?, ?, ?, ?, ?,?)
				""";

		jdbcTemplate.update(sql, dto.getFieldCode().trim().toUpperCase(), dto.getFieldName().trim(),
				dto.getHtmlElementId().trim(), dto.getInputType().trim().toUpperCase(), dto.getRegexPattern(),
				dto.getRegexErrorMessage(), dto.getMaxLength(),dto.getModuleId());
	}

	@Override
	public void mapFieldToTab(ModuleSetupDto dto) {

		String sql = """
				INSERT INTO dbo.CMS_MODULE_TAB_FIELD_MAPPING
				    (MODULE_ID, TAB_ID, FIELD_ID, DISPLAY_ORDER)
				VALUES (?, ?, ?, ?)
				""";

		jdbcTemplate.update(sql, dto.getModuleId(), dto.getTabId(), dto.getFieldId(),
				dto.getDisplayOrder() == null ? 1 : dto.getDisplayOrder());
	}

	@Override
	public List<FieldConfigurationDto> getModuleFieldConfiguration(Integer moduleId) {

		String sql = """
				SELECT
				    M.MODULE_ID,
				    M.MODULE_CODE,
				    T.TAB_ID,
				    T.TAB_NAME,
				    F.FIELD_ID,
				    F.FIELD_CODE,
				    F.FIELD_NAME,
				    F.HTML_ELEMENT_ID,
				    F.INPUT_TYPE,
				    F.REGEX_PATTERN,
				    F.REGEX_ERROR_MESSAGE,
				    F.MAX_LENGTH,
				    MF.DISPLAY_ORDER,
				    COALESCE(C.IS_MANDATORY, 1) AS IS_MANDATORY
				FROM dbo.CMS_MODULE_TAB_FIELD_MAPPING MF
				INNER JOIN dbo.CMS_MODULE_MASTER M
				    ON M.MODULE_ID = MF.MODULE_ID
				INNER JOIN dbo.CMS_MODULE_TAB_MASTER T
				    ON T.TAB_ID = MF.TAB_ID
				   AND T.MODULE_ID = MF.MODULE_ID
				INNER JOIN dbo.CMS_FIELD_MASTER F
				    ON F.FIELD_ID = MF.FIELD_ID
				    and F.MODULE_ID=MF.MODULE_ID
				LEFT JOIN dbo.CMS_MODULE_FIELD_CONFIG C
				    ON C.MODULE_ID = MF.MODULE_ID
				   AND C.FIELD_ID = MF.FIELD_ID
				WHERE MF.MODULE_ID = ?
				  AND MF.IS_ACTIVE = 1
				  AND M.IS_ACTIVE = 1
				  AND T.IS_ACTIVE = 1
				  AND F.IS_ACTIVE = 1
				ORDER BY T.DISPLAY_ORDER, MF.DISPLAY_ORDER, F.FIELD_NAME
				""";

		return jdbcTemplate.query(sql, (rs, rowNum) -> {

			FieldConfigurationDto dto = new FieldConfigurationDto();

			dto.setModuleId(rs.getInt("MODULE_ID"));
			dto.setModuleCode(rs.getString("MODULE_CODE"));
			dto.setTabId(rs.getInt("TAB_ID"));
			dto.setTabName(rs.getString("TAB_NAME"));

			dto.setFieldId(rs.getInt("FIELD_ID"));
			dto.setFieldCode(rs.getString("FIELD_CODE"));
			dto.setFieldName(rs.getString("FIELD_NAME"));
			dto.setHtmlElementId(rs.getString("HTML_ELEMENT_ID"));
			dto.setInputType(rs.getString("INPUT_TYPE"));

			dto.setRegexPattern(rs.getString("REGEX_PATTERN"));
			dto.setRegexErrorMessage(rs.getString("REGEX_ERROR_MESSAGE"));

			int maxLength = rs.getInt("MAX_LENGTH");
			dto.setMaxLength(rs.wasNull() ? null : maxLength);

			dto.setDisplayOrder(rs.getInt("DISPLAY_ORDER"));
			dto.setMandatory(rs.getBoolean("IS_MANDATORY"));

			return dto;
		}, moduleId);
	}

	@Override
	public void saveFieldConfiguration(Integer moduleId, Integer fieldId, Boolean mandatory, String updatedBy) {

		String auditSql = """
				INSERT INTO dbo.CMS_MODULE_FIELD_CONFIG_AUDIT
				(
				    MODULE_ID, FIELD_ID,
				    OLD_IS_MANDATORY, NEW_IS_MANDATORY, UPDATED_BY
				)
				SELECT ?, ?, C.IS_MANDATORY, ?, ?
				FROM dbo.CMS_MODULE_FIELD_CONFIG C
				WHERE C.MODULE_ID = ? AND C.FIELD_ID = ?
				""";

		jdbcTemplate.update(auditSql, moduleId, fieldId, mandatory, updatedBy, moduleId, fieldId);

		String insertSql = """
				INSERT INTO dbo.CMS_MODULE_FIELD_CONFIG
				    (MODULE_ID, FIELD_ID, IS_MANDATORY, UPDATED_BY)
				SELECT ?, ?, ?, ?
				WHERE EXISTS
				(
				    SELECT 1
				    FROM dbo.CMS_MODULE_TAB_FIELD_MAPPING MF
				    INNER JOIN dbo.CMS_MODULE_MASTER M
				        ON M.MODULE_ID = MF.MODULE_ID
				    INNER JOIN dbo.CMS_FIELD_MASTER F
				        ON F.FIELD_ID = MF.FIELD_ID
				    WHERE MF.MODULE_ID = ?
				      AND MF.FIELD_ID = ?
				      AND MF.IS_ACTIVE = 1
				      AND M.IS_ACTIVE = 1
				      AND F.IS_ACTIVE = 1
				)
				AND NOT EXISTS
				(
				    SELECT 1
				    FROM dbo.CMS_MODULE_FIELD_CONFIG C
				    WHERE C.MODULE_ID = ?
				      AND C.FIELD_ID = ?
				)
				""";

		int inserted = jdbcTemplate.update(insertSql, moduleId, fieldId, mandatory, updatedBy, moduleId, fieldId,
				moduleId, fieldId);

		if (inserted == 0) {

			String updateSql = """
					UPDATE C
					SET C.IS_MANDATORY = ?,
					    C.UPDATED_BY = ?,
					    C.UPDATED_DATE = SYSDATETIME()
					FROM dbo.CMS_MODULE_FIELD_CONFIG C
					WHERE C.MODULE_ID = ?
					  AND C.FIELD_ID = ?
					  AND EXISTS
					  (
					      SELECT 1
					      FROM dbo.CMS_MODULE_TAB_FIELD_MAPPING MF
					      WHERE MF.MODULE_ID = C.MODULE_ID
					        AND MF.FIELD_ID = C.FIELD_ID
					        AND MF.IS_ACTIVE = 1
					  )
					""";

			int updated = jdbcTemplate.update(updateSql, mandatory, updatedBy, moduleId, fieldId);

			if (updated == 0) {
				throw new IllegalArgumentException("Field does not belong to the selected module.");
			}

			/*
			 * For updates, record the previous value in audit. This is done before update
			 * in the transaction. The insert is performed below in the service-level
			 * transaction only when a configuration already exists.
			 */
		}
	}

	@Override
	public List<FieldDto> getAllFields() {

		String sql = """
				SELECT FIELD_ID, FIELD_CODE, FIELD_NAME,
				       HTML_ELEMENT_ID, INPUT_TYPE,
				       REGEX_PATTERN, REGEX_ERROR_MESSAGE, MAX_LENGTH
				FROM dbo.CMS_FIELD_MASTER
				WHERE IS_ACTIVE = 1
				ORDER BY FIELD_NAME
				""";

		return jdbcTemplate.query(sql, (rs, rowNum) -> {

			FieldDto dto = new FieldDto();
			dto.setFieldId(rs.getInt("FIELD_ID"));
			dto.setFieldCode(rs.getString("FIELD_CODE"));
			dto.setFieldName(rs.getString("FIELD_NAME"));
			dto.setHtmlElementId(rs.getString("HTML_ELEMENT_ID"));
			dto.setInputType(rs.getString("INPUT_TYPE"));
			dto.setRegexPattern(rs.getString("REGEX_PATTERN"));
			dto.setRegexErrorMessage(rs.getString("REGEX_ERROR_MESSAGE"));

			int maxLength = rs.getInt("MAX_LENGTH");
			dto.setMaxLength(rs.wasNull() ? null : maxLength);

			return dto;
		});
	}
	
	@Override
	public List<ModuleSetupDto> getAllTabs() {

	    String sql = """
	        SELECT
	            TAB_ID,
	            MODULE_ID,
	            TAB_CODE,
	            TAB_NAME,
	            DISPLAY_ORDER
	        FROM CMS_MODULE_TAB_MASTER
	        WHERE IS_ACTIVE = 1
	        ORDER BY MODULE_ID, DISPLAY_ORDER
	        """;

	    return jdbcTemplate.query(sql, (rs, rowNum) -> {

	        ModuleSetupDto dto = new ModuleSetupDto();

	        dto.setTabId(rs.getInt("TAB_ID"));
	        dto.setModuleId(rs.getInt("MODULE_ID"));
	        dto.setTabCode(rs.getString("TAB_CODE"));
	        dto.setTabName(rs.getString("TAB_NAME"));
	        dto.setDisplayOrder(rs.getInt("DISPLAY_ORDER"));

	        return dto;
	    });
	}
	
	@Override
	public List<FieldConfigurationDto> getModuleFieldConfigurationByCode(
	        String moduleCode) {

	    if (moduleCode == null || moduleCode.trim().isEmpty()) {
	        throw new IllegalArgumentException("Module code is required.");
	    }

	    String sql = """
	        SELECT
	            M.MODULE_ID AS moduleId,
	            M.MODULE_CODE AS moduleCode,
	            M.MODULE_NAME AS moduleName,

	            T.TAB_ID AS tabId,
	            T.TAB_CODE AS tabCode,
	            T.TAB_NAME AS tabName,
	            T.DISPLAY_ORDER AS tabDisplayOrder,

	            F.FIELD_ID AS fieldId,
	            F.FIELD_CODE AS fieldCode,
	            F.FIELD_NAME AS fieldName,
	            F.HTML_ELEMENT_ID AS htmlElementId,
	            F.INPUT_TYPE AS inputType,

	            F.REGEX_PATTERN AS regexPattern,
	            F.REGEX_ERROR_MESSAGE AS validationMessage,
	            F.MAX_LENGTH AS maxLength,

	            ISNULL(C.IS_MANDATORY, 0) AS mandatory

	        FROM dbo.CMS_MODULE_MASTER M

	        INNER JOIN dbo.CMS_MODULE_TAB_FIELD_MAPPING MAP
	            ON MAP.MODULE_ID = M.MODULE_ID
	            AND MAP.IS_ACTIVE = 1

	        INNER JOIN dbo.CMS_MODULE_TAB_MASTER T
	            ON T.MODULE_ID = MAP.MODULE_ID
	            AND T.TAB_ID = MAP.TAB_ID
	            AND T.IS_ACTIVE = 1

	        INNER JOIN dbo.CMS_FIELD_MASTER F
	            ON F.FIELD_ID = MAP.FIELD_ID
	            and F.MODULE_ID =MAP.MODULE_ID
	            AND F.IS_ACTIVE = 1

	        LEFT JOIN dbo.CMS_MODULE_FIELD_CONFIG C
	            ON C.MODULE_ID = M.MODULE_ID
	            AND C.FIELD_ID = F.FIELD_ID

	        WHERE M.MODULE_CODE = ?
	          AND M.IS_ACTIVE = 1

	        ORDER BY
	            T.DISPLAY_ORDER,
	            MAP.DISPLAY_ORDER,
	            F.FIELD_NAME
	        """;

	    try {

	        return jdbcTemplate.query(
	                sql,
	                new BeanPropertyRowMapper<>(FieldConfigurationDto.class),
	                moduleCode.trim()
	        );

	    } catch (DataAccessException e) {

	        throw new RuntimeException(
	                "Unable to retrieve field configuration for module: "
	                        + moduleCode,
	                e
	        );
	    }
	}
	@Override
	public boolean existsActiveFieldCode(Integer moduleId, String fieldCode) {

	    String sql = """
	        SELECT CASE
	            WHEN EXISTS (
	                SELECT 1
	                FROM dbo.CMS_FIELD_MASTER
	                WHERE MODULE_ID = ?
	                  AND FIELD_CODE = ?
	                  AND IS_ACTIVE = 1
	            )
	            THEN 1
	            ELSE 0
	        END
	        """;

	    Integer count = jdbcTemplate.queryForObject(
	            sql,
	            Integer.class,
	            moduleId,
	            fieldCode.trim()
	    );

	    return count != null && count == 1;
	}
}
