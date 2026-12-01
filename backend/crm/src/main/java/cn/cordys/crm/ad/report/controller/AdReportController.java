package cn.cordys.crm.ad.report.controller;

import cn.cordys.common.constants.PermissionConstants;
import cn.cordys.common.dto.ExportHeadDTO;
import cn.cordys.common.exception.GenericException;
import cn.cordys.common.pager.PagerWithOption;
import cn.cordys.common.permission.CsPermission;
import cn.cordys.context.OrganizationContext;
import cn.cordys.crm.ad.report.dto.request.AdDownstreamReportRequest;
import cn.cordys.crm.ad.report.dto.response.AdDownstreamReportResponse;
import cn.cordys.crm.ad.report.service.AdReportService;
import cn.idev.excel.EasyExcel;
import cn.idev.excel.write.metadata.style.WriteCellStyle;
import cn.idev.excel.write.metadata.style.WriteFont;
import cn.idev.excel.write.style.HorizontalCellStyleStrategy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.HashMap;

/**
 * 广告报表控制器（M6，V3.1 广告报表）。
 *
 * <p>纯只读聚合查询端点。无写操作，不标注 {@code @OperationLog}。
 * 接口级权限由 {@link CsPermission} 依据 {@link PermissionConstants#AD_REPORT_READ} 校验。</p>
 */
@Tag(name = "广告报表")
@RestController
@RequestMapping("/api/ad/report")
public class AdReportController {

    @Resource
    private AdReportService adReportService;

    private String orgId() {
        return OrganizationContext.getOrganizationId();
    }

    @GetMapping("/order-summary")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "订单汇总：按状态统计数量和金额")
    public List<Map<String, Object>> orderSummary() {
        return adReportService.orderSummary(orgId());
    }

    @GetMapping("/payment-summary")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "付款汇总：已付/未付/逾期金额")
    public Map<String, BigDecimal> paymentSummary() {
        return adReportService.paymentSummary(orgId());
    }

    @GetMapping("/monthly-trend")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "月度趋势：指定年份每月订单数+金额")
    public List<Map<String, Object>> monthlyTrend(@RequestParam("year") int year) {
        return adReportService.monthlyTrend(orgId(), year);
    }

    @GetMapping("/{code}")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "配置化报表（order-execution/receivable-payable/collection/media/contract-missing/seal）")
    public Object report(@PathVariable("code") String code) {
        return adReportService.reportByCode(code, orgId());
    }

    @PostMapping("/downstream-media/page")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "下游客户报表：分页明细")
    public PagerWithOption<List<AdDownstreamReportResponse>> downstreamMediaPage(
            @RequestBody AdDownstreamReportRequest request) {
        return adReportService.downstreamMediaPage(request, orgId());
    }

    @PostMapping("/downstream-media/export")
    @CsPermission(PermissionConstants.AD_REPORT_READ)
    @Operation(summary = "下游客户报表：按筛选条件导出 Excel")
    public void downstreamMediaExport(@RequestBody AdDownstreamReportRequest request, HttpServletResponse response) {
        List<AdDownstreamReportResponse> data = adReportService.downstreamMediaExport(request, orgId());
        List<ExportHeadDTO> headList = request.getHeadList();
        if (headList == null || headList.isEmpty()) {
            headList = new ArrayList<>();
            for (String key : DEFAULT_DOWNSTREAM_HEAD_KEYS) {
                headList.add(new ExportHeadDTO(key, key, null));
            }
        }
        List<List<String>> head = new ArrayList<>();
        for (ExportHeadDTO h : headList) {
            head.add(Arrays.asList(h.getTitle()));
        }
        List<List<Object>> rows = new ArrayList<>();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        for (AdDownstreamReportResponse r : data) {
            List<Object> row = new ArrayList<>();
            for (ExportHeadDTO h : headList) {
                Function<AdDownstreamReportResponse, Object> mapper = DOWNSTREAM_VALUE_MAPPER.get(h.getKey());
                if (mapper == null) {
                    mapper = DOWNSTREAM_VALUE_MAPPER.get(h.getTitle());
                }
                Object value = mapper == null ? null : mapper.apply(r);
                if (value instanceof java.util.Date date) {
                    value = fmt.format(date);
                }
                row.add(value == null ? "" : value);
            }
            rows.add(row);
        }
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            String fileName = "下游客户报表_" + System.currentTimeMillis() + ".xlsx";
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(fileName, "UTF-8"));
            EasyExcel.write(response.getOutputStream())
                    .head(head)
                    .registerWriteHandler(buildColumnWidthStrategy())
                    .registerWriteHandler(buildHorizontalStyleStrategy())
                    .sheet("下游客户报表")
                    .doWrite(rows);
        } catch (Exception e) {
            throw new GenericException("导出失败：" + e.getMessage());
        }
    }

    /** 列宽策略：按表头中英文字符数自适应（与订单导出一致）。 */
    private cn.idev.excel.write.style.column.AbstractHeadColumnWidthStyleStrategy buildColumnWidthStrategy() {
        return new cn.idev.excel.write.style.column.AbstractHeadColumnWidthStyleStrategy() {
            @Override
            protected Integer columnWidth(cn.idev.excel.metadata.Head head, Integer columnIndex) {
                String headName = head.getHeadNameList().getFirst();
                int width = 0;
                for (char c : headName.toCharArray()) {
                    width += (c >= 0x4e00 && c <= 0x9fa5) ? 3 : 2;
                }
                return Math.min(Math.max(width + 6, 12), 60);
            }
        };
    }

    /** 表头深灰底白字加粗居中 + 数据行细边框垂直居中（与订单导出一致）。 */
    private HorizontalCellStyleStrategy buildHorizontalStyleStrategy() {
        WriteCellStyle headStyle = new WriteCellStyle();
        headStyle.setFillForegroundColor(IndexedColors.GREY_50_PERCENT.getIndex());
        headStyle.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        WriteFont headFont = new WriteFont();
        headFont.setFontName("微软雅黑");
        headFont.setFontHeightInPoints((short) 11);
        headFont.setBold(true);
        headFont.setColor(IndexedColors.WHITE.getIndex());
        headStyle.setWriteFont(headFont);
        headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        headStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        WriteCellStyle contentStyle = new WriteCellStyle();
        WriteFont contentFont = new WriteFont();
        contentFont.setFontName("微软雅黑");
        contentFont.setFontHeightInPoints((short) 10);
        contentStyle.setWriteFont(contentFont);
        contentStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        contentStyle.setHorizontalAlignment(HorizontalAlignment.LEFT);
        contentStyle.setBorderTop(BorderStyle.THIN);
        contentStyle.setBorderBottom(BorderStyle.THIN);
        contentStyle.setBorderLeft(BorderStyle.THIN);
        contentStyle.setBorderRight(BorderStyle.THIN);

        return new HorizontalCellStyleStrategy(headStyle, contentStyle);
    }

    private static final List<String> DEFAULT_DOWNSTREAM_HEAD_KEYS = Arrays.asList(
            "deliveryStartDate", "upstreamAgentName", "customerName", "orderName", "mediaPaymentStatus",
            "downstreamMediaName", "payableAmount", "noRebateAmount", "rebateMode", "rebateValue", "rebateAmount",
            "actualPayable", "cumulativePaid");

    private static final Map<String, Function<AdDownstreamReportResponse, Object>> DOWNSTREAM_VALUE_MAPPER = new HashMap<>();

    static {
        DOWNSTREAM_VALUE_MAPPER.put("deliveryStartDate", AdDownstreamReportResponse::getDeliveryStartDate);
        DOWNSTREAM_VALUE_MAPPER.put("upstreamAgentName", AdDownstreamReportResponse::getUpstreamAgentName);
        DOWNSTREAM_VALUE_MAPPER.put("customerName", AdDownstreamReportResponse::getCustomerName);
        DOWNSTREAM_VALUE_MAPPER.put("orderNo", AdDownstreamReportResponse::getOrderNo);
        DOWNSTREAM_VALUE_MAPPER.put("mediaPaymentStatus", r -> {
            if (r.getMediaPaymentStatus() == null) return "";
            if (r.getMediaPaymentStatus() == 20) return "已支付";
            if (r.getMediaPaymentStatus() == 10) return "部分支付";
            return "未支付";
        });
        DOWNSTREAM_VALUE_MAPPER.put("orderName", AdDownstreamReportResponse::getOrderName);
        DOWNSTREAM_VALUE_MAPPER.put("cumulativePaid", AdDownstreamReportResponse::getCumulativePaid);
        DOWNSTREAM_VALUE_MAPPER.put("downstreamMediaName", AdDownstreamReportResponse::getDownstreamMediaName);
        DOWNSTREAM_VALUE_MAPPER.put("mediaType", AdDownstreamReportResponse::getMediaType);
        DOWNSTREAM_VALUE_MAPPER.put("payableAmount", AdDownstreamReportResponse::getPayableAmount);
        DOWNSTREAM_VALUE_MAPPER.put("noRebateAmount", AdDownstreamReportResponse::getNoRebateAmount);
        DOWNSTREAM_VALUE_MAPPER.put("rebateMode", r -> {
            if (r.getRebateMode() == null) return "";
            return r.getRebateMode() == 10 ? "比例" : (r.getRebateMode() == 20 ? "固定金额" : "");
        });
        DOWNSTREAM_VALUE_MAPPER.put("rebateValue", AdDownstreamReportResponse::getRebateValue);
        DOWNSTREAM_VALUE_MAPPER.put("rebateAmount", AdDownstreamReportResponse::getRebateAmount);
        DOWNSTREAM_VALUE_MAPPER.put("actualPayable", AdDownstreamReportResponse::getActualPayable);
    }
}
