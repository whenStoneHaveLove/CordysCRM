<template>
  <div class="advertising-page">
    <n-spin :show="loading">
      <n-card v-if="detail" :bordered="false">
        <template #header>
          <n-space align="center">
            <span>{{ detail.order.orderName || detail.order.orderNo }}</span>
            <n-tag :type="statusTagType(detail.order.status)">{{ getAdOrderStatusLabel(detail.order.status) }}</n-tag>
            <n-tag v-if="detail.order.needsRedInvoice === 1" type="error">{{
              t('advertising.order.detail.redInvoice')
            }}</n-tag>
          </n-space>
        </template>
        <template #header-extra>
          <n-space>
            <n-button
              v-if="detail.order.status === 0"
              v-permission="['AD_ORDER:SUBMIT']"
              type="primary"
              @click="handleSubmit"
              >提交</n-button
            >
            <n-button
              v-if="detail.order.status === 10"
              v-permission="['AD_ORDER:APPROVE']"
              type="primary"
              @click="openModal('approve')"
              >审核通过</n-button
            >
            <n-button v-if="detail.order.status === 10" v-permission="['AD_ORDER:REJECT']" @click="openModal('reject')"
              >驳回</n-button
            >
            <n-button
              v-if="detail.order.status === 45"
              v-permission="['AD_ORDER:CONFIRM_EXECUTE']"
              type="primary"
              @click="handleConfirmExecute"
              >确认下单</n-button
            >
            <n-button
              v-if="detail.order.status !== 90 && detail.order.status !== 100"
              v-permission="['AD_ORDER:VOID']"
              type="warning"
              @click="openModal('void')"
            >
              作废
            </n-button>
            <n-button
              v-if="detail.order.status === 80"
              v-permission="['AD_ORDER:FORCE_ARCHIVE']"
              type="error"
              @click="openModal('forceArchive')"
              >强制归档</n-button
            >
            <n-button @click="goBack">返回</n-button>
          </n-space>
        </template>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.base') }}</n-divider>
        <n-descriptions label-placement="left" :column="3" bordered size="small">
          <n-descriptions-item label="订单编号">{{ detail.order.orderNo || '-' }}</n-descriptions-item>
          <n-descriptions-item label="订单名称">{{ detail.order.orderName || '-' }}</n-descriptions-item>
          <n-descriptions-item label="业务主体">{{
            getEntityName('entity', detail.order.businessEntityId) || '-'
          }}</n-descriptions-item>
          <n-descriptions-item label="客户名称">{{
            getEntityName('customer', detail.order.customerId) || '-'
          }}</n-descriptions-item>
          <n-descriptions-item label="行业类别">{{
            industryLabelMap[detail.order.industryCode ?? ''] || detail.order.industryCode || '-'
          }}</n-descriptions-item>
          <n-descriptions-item label="签约主体">{{ detail.order.signingEntity || '-' }}</n-descriptions-item>
          <n-descriptions-item label="上游代理">{{ upstreamAgentName || '-' }}</n-descriptions-item>
          <n-descriptions-item label="代理订单号">{{ detail.order.agentOrderNo || '-' }}</n-descriptions-item>
          <n-descriptions-item label="下游客户">{{ downstreamMediaNames || '-' }}</n-descriptions-item>
          <n-descriptions-item label="关联合同">
            <n-button v-if="detail.contractId" text type="primary" size="small" @click="openContractDetail">
              {{ [detail.contractNo, detail.contractName].filter(Boolean).join(' ') || detail.contractId }}
            </n-button>
            <span v-else>{{ [detail.contractNo, detail.contractName].filter(Boolean).join(' ') || '-' }}</span>
          </n-descriptions-item>
          <n-descriptions-item label="订单类型">{{ getAdOrderTypeLabel(detail.order.orderType) }}</n-descriptions-item>
          <n-descriptions-item label="收款方式">{{
            getAdReceiptMethodLabel(detail.order.receiptMethod)
          }}</n-descriptions-item>
          <template v-if="detail.order.receiptMethod === 20">
            <n-descriptions-item label="账期天数">{{
              detail.order.receiptAccountPeriodDays != null ? `${detail.order.receiptAccountPeriodDays}天` : '-'
            }}</n-descriptions-item>
            <n-descriptions-item label="收款截止日期">{{ receiptDeadlineDate }}</n-descriptions-item>
          </template>
          <template v-else-if="detail.order.receiptMethod === 10">
            <n-descriptions-item label="预收模式">{{
              getAdModeLabel(detail.order.receiptPrepayMode)
            }}</n-descriptions-item>
            <n-descriptions-item v-if="detail.order.receiptPrepayMode === 10" label="预收比例%">{{
              detail.order.receiptPrepayRatio != null ? `${detail.order.receiptPrepayRatio}%` : '-'
            }}</n-descriptions-item>
            <n-descriptions-item v-if="detail.order.receiptPrepayMode === 20" label="预收金额">{{
              fmtAmount(detail.order.receiptPrepayAmount)
            }}</n-descriptions-item>
            <n-descriptions-item label="收款截止日期">{{ receiptDeadlineDate }}</n-descriptions-item>
          </template>
          <n-descriptions-item label="付款方式">{{
            getAdPaymentMethodLabel(detail.order.paymentMethod)
          }}</n-descriptions-item>
          <n-descriptions-item label="投放起始">{{ fmtDate(detail.order.deliveryStartDate) }}</n-descriptions-item>
          <n-descriptions-item label="投放结束">{{ fmtDate(detail.order.deliveryEndDate) }}</n-descriptions-item>
          <n-descriptions-item label="投放量">{{ detail.order.deliveryVolume || '-' }}</n-descriptions-item>
          <n-descriptions-item label="币种">{{ detail.order.currency || '-' }}</n-descriptions-item>
          <n-descriptions-item label="下单人">{{ getUserName(detail.order.creatorId) }}</n-descriptions-item>
          <n-descriptions-item label="备注" :span="3">{{ detail.order.remark || '-' }}</n-descriptions-item>
        </n-descriptions>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.base') }} - 金额</n-divider>
        <n-descriptions label-placement="left" :column="3" bordered size="small">
          <n-descriptions-item :label="t('advertising.order.column.totalAmount')">{{
            fmtAmount(detail.order.totalAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.receivable')">{{
            fmtAmount(detail.order.receivableAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.rebate')">{{
            fmtAmount(detail.order.rebateAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.mediaPayable')">{{
            fmtAmount(detail.order.mediaPayableAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.actualMediaPayable')">{{
            fmtAmount(detail.order.actualMediaPayableAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.mediaRebate')">{{
            fmtAmount(detail.order.mediaRebateAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.receivableRebateRatio')">
            {{ fmtRatio(receivableRebateRatio) }}
          </n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.payableRebateRatio')">
            {{ fmtRatio(payableRebateRatio) }}
          </n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.column.orderIncome')">{{
            fmtAmount(detail.order.orderIncomeAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.detail.amount.received')">{{
            fmtAmount(detail.order.receivedAmount)
          }}</n-descriptions-item>
          <n-descriptions-item :label="t('advertising.order.detail.amount.mediaPaid')">{{
            fmtAmount(detail.order.mediaPaidAmount)
          }}</n-descriptions-item>
        </n-descriptions>

        <template v-if="detail.downstreamMediaPayables && detail.downstreamMediaPayables.length > 0">
          <n-divider title-placement="center" class="payable-subtitle-divider">
            <span class="payable-subtitle">下游客户付款返点明细</span>
          </n-divider>
          <div v-for="(p, idx) in detail.downstreamMediaPayables" :key="p.downstreamMediaId" class="payable-card">
            <div class="payable-card-title">
              <span class="payable-card-index">{{ idx + 1 }}</span>
              <span class="payable-card-name">{{ p.downstreamMediaName }}</span>
            </div>
            <n-descriptions label-placement="left" :column="3" bordered size="small">
              <n-descriptions-item label="应付金额">{{ fmtAmount(p.payableAmount) }}</n-descriptions-item>
              <n-descriptions-item label="不记返金额">{{ fmtAmount(p.noRebateAmount) }}</n-descriptions-item>
              <n-descriptions-item label="返点方式">
                {{ p.rebateMode === 10 ? '比例' : p.rebateMode === 20 ? '固定金额' : '-' }}
              </n-descriptions-item>
              <n-descriptions-item label="返点值">
                {{ p.rebateMode === 10 ? fmtAmount(p.rebateValue) + '%' : fmtAmount(p.rebateValue) }}
              </n-descriptions-item>
              <n-descriptions-item label="返点金额">{{ fmtAmount(p.rebateAmount) }}</n-descriptions-item>
              <n-descriptions-item label="实际应付">{{ fmtAmount(p.actualPayable) }}</n-descriptions-item>
              <n-descriptions-item label="累计已付">{{ fmtAmount(p.cumulativePaid) }}</n-descriptions-item>
              <n-descriptions-item label="付款方式">
                {{ p.paymentMethod === 10 ? '预付' : p.paymentMethod === 20 ? '后付' : '-' }}
              </n-descriptions-item>
              <template v-if="p.paymentMethod === 10">
                <n-descriptions-item label="预付模式">
                  {{ p.paymentPrepayMode === 10 ? '比例' : p.paymentPrepayMode === 20 ? '固定金额' : '-' }}
                </n-descriptions-item>
                <n-descriptions-item label="预付比例/金额">
                  {{
                    p.paymentPrepayMode === 10
                      ? fmtAmount(p.paymentPrepayRatio) + '%'
                      : fmtAmount(p.paymentPrepayAmount)
                  }}
                </n-descriptions-item>
                <n-descriptions-item label="预付截止日">
                  {{ fmtDateTime(p.paymentPrepayDeadline) }}
                </n-descriptions-item>
              </template>
              <template v-else-if="p.paymentMethod === 20">
                <n-descriptions-item label="后付触发">
                  {{
                    p.paymentPostpayTrigger === 10
                      ? '收到上游全款'
                      : p.paymentPostpayTrigger === 20
                      ? '执行完成X天'
                      : '-'
                  }}
                </n-descriptions-item>
                <n-descriptions-item v-if="p.paymentPostpayTrigger === 20" label="后付天数">
                  {{ p.paymentPostpayDays }}
                </n-descriptions-item>
              </template>
            </n-descriptions>
          </div>
          <n-descriptions label-placement="left" :column="3" bordered size="small" class="payable-total-row">
            <n-descriptions-item :label="t('advertising.order.detail.mediaPayableAmountTotal')">
              {{ fmtAmount(mediaPayableTotal) }}
            </n-descriptions-item>
            <n-descriptions-item label="实际应付总额（各客户累加）">
              {{ fmtAmount(actualPayableTotal) }}
            </n-descriptions-item>
          </n-descriptions>
        </template>

        <n-divider title-placement="left">审计信息</n-divider>
        <n-descriptions label-placement="left" :column="3" bordered size="small">
          <n-descriptions-item label="创建人">{{ getUserName(detail.order.createUser) }}</n-descriptions-item>
          <n-descriptions-item label="创建时间">{{ fmtDateTime(detail.order.createTime) }}</n-descriptions-item>
          <n-descriptions-item label="修改人">{{ getUserName(detail.order.updateUser) }}</n-descriptions-item>
          <n-descriptions-item label="修改时间">{{ fmtDateTime(detail.order.updateTime) }}</n-descriptions-item>
        </n-descriptions>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.attachment') }}</n-divider>

        <!-- 上传区域 -->
        <n-space v-if="detail.order.status === 0" justify="start" style="margin-bottom: 12px">
          <n-upload
            :custom-request="(opts: any) => handleUpload(10, opts)"
            :show-file-list="false"
            accept=".pdf,.jpg,.png,.doc,.docx,.xls,.xlsx"
          >
            <n-button type="primary" size="small" :loading="uploading">上传盖章排期（必需）</n-button>
          </n-upload>
          <n-upload
            :custom-request="(opts: any) => handleUpload(20, opts)"
            :show-file-list="false"
            accept=".pdf,.jpg,.png,.doc,.docx,.xls,.xlsx"
          >
            <n-button type="primary" size="small" :loading="uploading">上传邮件截图（必需）</n-button>
          </n-upload>
          <n-upload
            :custom-request="(opts: any) => handleUpload(40, opts)"
            :show-file-list="false"
            accept=".pdf,.jpg,.png,.doc,.docx,.xls,.xlsx"
          >
            <n-button size="small" :loading="uploading">补充协议（选填）</n-button>
          </n-upload>
          <n-upload :custom-request="(opts: any) => handleUpload(60, opts)" :show-file-list="false" accept=".eml">
            <n-button size="small" :loading="uploading">邮件记录(eml)（选填）</n-button>
          </n-upload>
        </n-space>

        <n-empty
          v-if="!detail.attachments || detail.attachments.length === 0"
          :description="'请上传盖章排期和邮件截图，或上传完整邮件记录(eml)'"
        />
        <n-space v-else vertical>
          <div v-for="att in detail.attachments" :key="att.id" class="flex items-center gap-2">
            <span class="max-w-[300px] truncate text-[var(--text-n2)]" :title="att.fileName || att.fileUrl">
              {{ att.fileName || att.fileUrl }}
            </span>
            <n-tag size="small">{{ attTypeLabel(att.type) }}</n-tag>
            <n-button size="tiny" type="primary" ghost @click.prevent="handlePreviewAtt(att)"> 预览 </n-button>
            <n-button size="tiny" type="primary" ghost @click.prevent="handleDownloadAtt(att)"> 下载 </n-button>
            <n-button
              v-if="detail.order.status === 0"
              text
              size="tiny"
              type="error"
              @click="handleDeleteAttachment(att.id)"
            >
              删除
            </n-button>
          </div>
        </n-space>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.change') }}</n-divider>
        <n-empty v-if="!executedChanges.length" description="暂无已执行的改单记录" />
        <n-space v-else vertical>
          <n-card v-for="ch in executedChanges" :key="ch.id" size="small">
            <n-space align="center" wrap>
              <span>改单ID: {{ ch.id }}</span>
              <n-tag type="success">{{ getAdOrderChangeStatusLabel(ch.status) }}</n-tag>
              <span>审批人: {{ getUserName(ch.approverId) }}</span>
              <span>审批时间: {{ fmtDateTime(ch.approvedAt) }}</span>
              <span>创建人: {{ getUserName(ch.createUser) }}</span>
              <span>创建时间: {{ fmtDateTime(ch.createTime) }}</span>
            </n-space>
            <div style="margin-top: 6px">原因: {{ ch.reason || '-' }}</div>
            <n-table
              v-if="changeCompareRows(ch).length"
              :bordered="true"
              size="small"
              :single-line="false"
              style="margin-top: 8px"
            >
              <thead>
                <tr>
                  <th style="width: 160px">变更字段</th>
                  <th>原值（改前）</th>
                  <th>新值（改后）</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(row, idx) in changeCompareRows(ch)" :key="idx">
                  <td>{{ row.label }}</td>
                  <td class="before-value">{{ row.before }}</td>
                  <td class="after-value">{{ row.after }}</td>
                </tr>
              </tbody>
            </n-table>

            <!-- 下游客户付款返点明细变更：结构化表格展示，避免裸 ID / [object Object] -->
            <template v-if="changeHasDownstream(ch)">
              <div style="margin-top: 10px; font-weight: 600">下游客户付款返点明细变更</div>
              <DownstreamMediaCompareTable
                :before="changeDownstreamBefore(ch)"
                :after="changeDownstreamAfter(ch)"
                :media-name-map="downstreamMediaNameCache"
              />
            </template>
          </n-card>
        </n-space>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.action') }}</n-divider>
        <n-empty
          v-if="!detail.allowedActions || detail.allowedActions.length === 0"
          :description="t('advertising.order.detail.allowedActions.empty')"
        />
        <n-space v-else>
          <n-tag v-for="(act, i) in detail.allowedActions" :key="i" :type="act.allowed ? 'success' : 'default'">
            {{ act.label || act.trigger }}
          </n-tag>
        </n-space>

        <n-divider title-placement="left">{{ t('advertising.order.detail.tab.log') }}</n-divider>
        <n-empty v-if="!detail.logs || detail.logs.length === 0" description="暂无操作记录" />
        <n-timeline v-else>
          <n-timeline-item v-for="log in detail.logs" :key="log.id" :time="fmtDateTime(log.createTime)">
            <template #header>
              <span class="log-header">{{ getLogActionLabel(log.action) }}</span>
              <span class="log-operator">操作人：{{ getUserName(log.operatorId) }}</span>
            </template>
            <div class="log-content">{{ formatLogChange(log) }}</div>
          </n-timeline-item>
        </n-timeline>
      </n-card>
    </n-spin>

    <n-modal v-model:show="actionModal.show" :title="actionModalTitle" preset="card" style="width: 480px">
      <n-space vertical>
        <div v-if="actionModal.type !== 'forceArchive'">
          <div class="action-modal-label">
            备注
            <span v-if="actionModal.type === 'reject'" class="required-mark">*</span>
          </div>
          <n-input
            v-model:value="actionModal.remark"
            type="textarea"
            :rows="3"
            :status="actionModal.type === 'reject' && !actionModal.remark.trim() ? 'error' : undefined"
            :placeholder="actionModal.type === 'reject' ? '请输入驳回原因（必填）' : '请输入备注'"
          />
        </div>
        <n-input-number
          v-else
          v-model:value="actionModal.badDebt"
          :min="0"
          :precision="2"
          :show-button="false"
          placeholder="坏账金额"
          style="width: 100%"
        />
      </n-space>
      <template #footer>
        <n-space justify="end">
          <n-button @click="closeModal">取消</n-button>
          <n-button type="primary" @click="handleActionConfirm">确定</n-button>
        </n-space>
      </template>
    </n-modal>

    <!-- 邮件记录(eml)预览：正文为不可信内容，用 sandbox iframe 渲染以阻止脚本执行 -->
    <n-modal v-model:show="emlPreviewVisible" preset="card" style="width: 900px" title="邮件记录预览">
      <n-spin :show="emlPreviewLoading">
        <template v-if="emlPreviewData">
          <n-descriptions label-placement="left" :column="1" bordered size="small">
            <n-descriptions-item label="主题">{{ emlPreviewData.subject || '-' }}</n-descriptions-item>
            <n-descriptions-item label="发件人">{{ emlPreviewData.from || '-' }}</n-descriptions-item>
            <n-descriptions-item label="收件人">{{ emlPreviewData.to?.join('; ') || '-' }}</n-descriptions-item>
            <n-descriptions-item v-if="emlPreviewData.cc?.length" label="抄送">
              {{ emlPreviewData.cc?.join('; ') }}
            </n-descriptions-item>
            <n-descriptions-item label="发送时间">
              {{ emlPreviewData.sentTime ? fmtDateTime(emlPreviewData.sentTime) : '-' }}
            </n-descriptions-item>
            <n-descriptions-item v-if="emlPreviewData.attachments?.length" label="邮件内附件">
              {{ emlPreviewData.attachments?.map((a) => a.name).join('、') }}
            </n-descriptions-item>
          </n-descriptions>
          <!-- sandbox 必须写空字符串：裸属性会被 vue-tsc 推断为 boolean，与 iframe 的 string 类型冲突 -->
          <iframe v-if="emlPreviewData.html" class="eml-preview-frame" sandbox="" :srcdoc="emlPreviewData.html" />
          <pre v-else class="eml-preview-text">{{ emlPreviewData.text || '无可显示的正文内容' }}</pre>
        </template>
      </n-spin>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue';
  import { useRoute, useRouter } from 'vue-router';
  import {
    NButton,
    NCard,
    NDescriptions,
    NDescriptionsItem,
    NDivider,
    NEmpty,
    NInput,
    NInputNumber,
    NModal,
    NSpace,
    NSpin,
    NTable,
    NTag,
    NTimeline,
    NTimelineItem,
    NUpload,
    useDialog,
    useMessage,
  } from 'naive-ui';

  import {
    AD_ORDER_CHANGE_FIELD_META,
    AdModeOptions,
    AdOrderTypeOptions,
    AdPaymentMethodOptions,
    AdPostpayTriggerOptions,
    AdReceiptMethodOptions,
    getAdModeLabel,
    getAdOrderChangeStatusLabel,
    getAdOrderStatusLabel,
    getAdOrderTypeLabel,
    getAdPaymentMethodLabel,
    getAdReceiptMethodLabel,
  } from '@lib/shared/enums/advertisingEnum';
  import { useI18n } from '@lib/shared/hooks/useI18n';
  import type { AdEmlPreview, AdOrderAttachment, AdOrderChange, AdOrderDetail } from '@lib/shared/models/advertising';

  import DownstreamMediaCompareTable from '../components/DownstreamMediaCompareTable.vue';

  import {
    approveAdOrder,
    confirmExecuteAdOrder,
    deleteAdOrderAttachment,
    forceArchiveAdOrder,
    getAdBusinessEntityPage,
    getAdCustomerPage,
    getAdDictPage,
    getAdDownstreamMediaPage,
    getAdOrderDetail,
    getAdUpstreamAgentPage,
    previewAdOrderEmlAttachment,
    submitAdOrder,
    uploadAdOrderAttachment,
    voidAdOrder,
  } from '@/api/modules';
  import useUserStore from '@/store/modules/user';

  import { AdvertisingRouteEnum } from '@/enums/routeEnum';

  import useUserMap from '../useUserMap';
  import { AD_SELECT_PAGE_PARAMS, calcRatio, fmtAmount, fmtDate, fmtDateTime, fmtRatio } from '../utils';

  const { t } = useI18n();
  const route = useRoute();
  const router = useRouter();
  const { loadUserMap, getUserName } = useUserMap();
  const message = useMessage();
  const dialog = useDialog();
  const userStore = useUserStore();

  const orderId = route.params.id as string;
  const loading = ref(false);
  const uploading = ref(false);
  const detail = ref<AdOrderDetail | null>(null);

  /** 收款截止日期：账期=投放结束+账期天数；预收=收款截止日期；其余为空。 */
  const receiptDeadlineDate = computed(() => {
    const o = detail.value?.order;
    if (!o) return '-';
    if (o.receiptMethod === 20) {
      if (o.deliveryEndDate == null || o.receiptAccountPeriodDays == null) return '-';
      const d = new Date(o.deliveryEndDate as number | string);
      if (Number.isNaN(d.getTime())) return '-';
      d.setDate(d.getDate() + o.receiptAccountPeriodDays);
      return fmtDate(d.getTime());
    }
    if (o.receiptMethod === 10) {
      return fmtDate(o.receiptPrepayDeadline);
    }
    return '-';
  });

  const mediaPayableTotal = computed(() => {
    return (detail.value?.downstreamMediaPayables || []).reduce((sum, p) => sum + Number(p.payableAmount || 0), 0);
  });

  // 应收返点比例 = 应收返点 / 订单金额
  const receivableRebateRatio = computed(() =>
    calcRatio(detail.value?.order.rebateAmount, detail.value?.order.totalAmount)
  );

  // 应付返点比例 = 应付返点 / 应付金额
  const payableRebateRatio = computed(() =>
    calcRatio(detail.value?.order.mediaRebateAmount, detail.value?.order.mediaPayableAmount)
  );

  // 实际应付总额(返点后) = 各客户 (应付金额 - 返点金额) 累加
  const actualPayableTotal = computed(() => {
    return (detail.value?.downstreamMediaPayables || []).reduce((sum, p) => {
      const payable = Number(p.payableAmount || 0);
      const rebate = Number(p.rebateAmount || 0);
      return sum + (payable - rebate);
    }, 0);
  });

  const actionModal = reactive<{
    show: boolean;
    type: '' | 'approve' | 'reject' | 'void' | 'forceArchive';
    remark: string;
    badDebt: number | null;
  }>({
    show: false,
    type: '',
    remark: '',
    badDebt: null,
  });

  const actionModalTitle = computed(() => {
    switch (actionModal.type) {
      case 'approve':
        return '审核通过';
      case 'reject':
        return '驳回';
      case 'void':
        return '作废订单';
      case 'forceArchive':
        return '强制归档';
      default:
        return '';
    }
  });

  function statusTagType(status?: number): 'success' | 'warning' | 'error' | 'info' | 'default' {
    switch (status) {
      case 0:
        return 'default';
      case 10:
        return 'warning';
      case 45:
      case 50:
      case 60:
        return 'info';
      case 80:
      case 90:
        return 'success';
      case 100:
        return 'error';
      default:
        return 'default';
    }
  }

  async function fetchDetail() {
    loading.value = true;
    try {
      detail.value = await getAdOrderDetail(orderId);
    } catch (e) {
      message.error((e as Error).message || '加载失败');
    } finally {
      loading.value = false;
    }
  }

  /** 实体名称缓存：type-key-id → name（用于详情页"业务主体/客户"ID 转名称） */
  const entityNameCache = reactive<Record<string, string>>({});

  /** 同步读取缓存，未命中时返回 id 兜底 */
  function getEntityName(type: 'entity' | 'customer', id?: string | null) {
    if (!id) return '';
    const key = `${type}-${id}`;
    return entityNameCache[key] || id;
  }

  /** 预加载业务主体/客户列表到缓存（页面挂载后调用） */
  async function loadEntityNames() {
    try {
      const [beRes, cuRes] = await Promise.all([
        getAdBusinessEntityPage({ ...AD_SELECT_PAGE_PARAMS }),
        getAdCustomerPage({ ...AD_SELECT_PAGE_PARAMS }),
      ]);
      (beRes.list || []).forEach((it: any) => {
        if (it.id) entityNameCache[`entity-${it.id}`] = it.name || '';
      });
      (cuRes.list || []).forEach((it: any) => {
        if (it.id) entityNameCache[`customer-${it.id}`] = it.customerName || it.name || '';
      });
    } catch {
      // 静默失败
    }
  }

  /** 下游客户名称缓存 */
  const downstreamMediaNameCache = reactive<Record<string, string>>({});

  /** 加载下游客户名称到缓存 */
  async function loadDownstreamMediaNames() {
    try {
      const res = await getAdDownstreamMediaPage({ ...AD_SELECT_PAGE_PARAMS });
      (res.list || []).forEach((it: any) => {
        // 接口返回的客户展示名是 resourceName（不是 name），否则名称会退化成裸 ID
        if (it.id) downstreamMediaNameCache[it.id] = it.resourceName || it.name || '';
      });
    } catch {
      // 静默失败
    }
  }

  /** 行业类别字典缓存：dictValue → dictLabel */
  const industryLabelMap = reactive<Record<string, string>>({});

  /** 加载行业类别字典 */
  async function loadIndustryDict() {
    try {
      const res = await getAdDictPage({ ...AD_SELECT_PAGE_PARAMS, dictCode: 'industry' });
      (res.list || []).forEach((it: any) => {
        const value = it.dictValue || it.id;
        if (value) industryLabelMap[value] = it.dictLabel || value;
      });
    } catch {
      // 静默失败
    }
  }

  /** 下游客户名称（逗号分隔） */
  const downstreamMediaNames = computed(() => {
    const ids = detail.value?.downstreamMediaIds;
    if (!ids || ids.length === 0) return '';
    return ids.map((id) => downstreamMediaNameCache[id] || id).join('、');
  });

  /** 上游代理名称缓存 */
  const upstreamAgentNameCache = reactive<Record<string, string>>({});

  /** 加载上游代理名称到缓存 */
  async function loadUpstreamAgentNames() {
    try {
      const res = await getAdUpstreamAgentPage({ ...AD_SELECT_PAGE_PARAMS });
      (res.list || []).forEach((it: any) => {
        if (it.id) upstreamAgentNameCache[it.id] = it.name || '';
      });
    } catch (e) {
      // 忽略加载失败
    }
  }

  /** 上游代理名称 */
  const upstreamAgentName = computed(() => {
    const id = detail.value?.order?.upstreamAgentId;
    if (!id) return '';
    return upstreamAgentNameCache[id] || id;
  });

  /** 操作记录 action 中文映射 */
  function getLogActionLabel(action?: string): string {
    const map: Record<string, string> = {
      SUBMIT: '提交审核',
      APPROVE: '审核通过',
      REJECT: '驳回',
      CHANGE: '提交改单',
      APPLY_CHANGE: '申请改单',
      CHANGE_APPROVED: '改单通过',
      CHANGE_REJECTED: '改单驳回',
      CHANGE_EXECUTED: '改单执行',
      CHANGE_MONEY_SIDE: '金额差异',
      CONFIRM_EXECUTE: '确认执行',
      AUTO_OVERDUE: '到期自动结算',
      AUTO_ARCHIVE: '自动归档',
      AUTO_PREPAY: '自动推算预付',
      AUTO_EXECUTE: '自动进入执行',
      COMPLETE_EXECUTE: '完成执行',
      ARCHIVE: '归档',
      FORCE_ARCHIVE: '强制归档',
      SUBMIT_ARCHIVE: '提交归档',
      APPROVE_ARCHIVE: '归档通过',
      REJECT_ARCHIVE: '归档驳回',
      UPLOAD_DOUBLE_SEAL: '上传双盖',
      VOID: '作废',
    };
    return action && map[action] ? map[action] : action || '-';
  }

  /** 改单变更字段：把英文 key 转中文 label（用 AD_ORDER_CHANGE_FIELD_META 映射） */
  function formatChangeFields(value?: string | null): string {
    if (!value) return '-';
    let fields: string[] = [];
    if (value.trim().startsWith('[')) {
      try {
        const arr = JSON.parse(value);
        if (Array.isArray(arr)) fields = arr;
      } catch {
        // ignore
      }
    } else {
      fields = value
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
    }
    if (!fields.length) return '-';
    return fields.map((f) => AD_ORDER_CHANGE_FIELD_META.find((m) => m.field === f)?.label || f).join('、');
  }

  /** 只展示已执行(40)的改单记录 */
  const executedChanges = computed(() => {
    const changes = detail.value?.changes;
    if (!changes || !changes.length) return [];
    return changes.filter((c) => c.status === 40);
  });

  /** 枚举 Options 映射（用于改单字段前后值转名称） */
  const enumOptionsMap: Record<string, { label: string; value: number }[]> = {
    'enum-orderType': AdOrderTypeOptions as { label: string; value: number }[],
    'enum-rebateMode': AdModeOptions as { label: string; value: number }[],
    'enum-receiptMethod': AdReceiptMethodOptions as { label: string; value: number }[],
    'enum-paymentMethod': AdPaymentMethodOptions as { label: string; value: number }[],
    'enum-prepayMode': AdModeOptions as { label: string; value: number }[],
    'enum-postpayTrigger': AdPostpayTriggerOptions as { label: string; value: number }[],
  };

  function changeValLabel(field: string, v: any): string {
    if (v === null || v === undefined || v === '') return '-';
    const meta = AD_ORDER_CHANGE_FIELD_META.find((m) => m.field === field);
    if (!meta) return String(v);
    if (meta.type === 'date') {
      const ts = Number(v);
      if (!Number.isNaN(ts) && String(v).length >= 10) {
        const d = new Date(ts < 1e12 ? ts * 1000 : ts);
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${y}-${m}-${day}`;
      }
      return String(v).slice(0, 10);
    }
    if (meta.control === 'select-customer') return entityNameCache[`customer-${v}`] || String(v);
    if (meta.control === 'select-businessEntity') return entityNameCache[`entity-${v}`] || String(v);
    if (meta.control && enumOptionsMap[meta.control]) {
      const found = enumOptionsMap[meta.control].find((o) => String(o.value) === String(v));
      return found ? found.label : String(v);
    }
    return String(v);
  }

  function parseChangeFields(value?: string | null): string[] {
    if (!value) return [];
    if (value.trim().startsWith('[')) {
      try {
        const arr = JSON.parse(value);
        return Array.isArray(arr) ? arr : [];
      } catch {
        // ignore
      }
    }
    return value
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
  }

  function parseSnapshotJson(value?: string | null): Record<string, any> {
    if (!value) return {};
    try {
      return JSON.parse(value);
    } catch {
      return {};
    }
  }

  /** 下游客户明细相关的特殊变更字段，走独立结构化表格渲染 */
  const DOWNSTREAM_SPECIAL_FIELDS = ['downstreamMediaIds', 'downstreamMediaPayables'];

  /** 单个改单的字段前后值对比行（排除下游客户明细等结构化字段） */
  function changeCompareRows(ch: AdOrderChange): { label: string; before: string; after: string }[] {
    const before = parseSnapshotJson(ch.snapshotBefore);
    const after = parseSnapshotJson(ch.snapshotAfter);
    const fields = parseChangeFields(ch.changeFields);
    return fields
      .filter((field) => !DOWNSTREAM_SPECIAL_FIELDS.includes(field))
      .map((field) => {
        const meta = AD_ORDER_CHANGE_FIELD_META.find((m) => m.field === field);
        return {
          label: meta?.label || field,
          before: changeValLabel(field, before[field]),
          after: changeValLabel(field, after[field]),
        };
      });
  }

  /** 该改单是否涉及下游客户付款返点明细变更 */
  function changeHasDownstream(ch: AdOrderChange): boolean {
    return parseChangeFields(ch.changeFields).some((f) => DOWNSTREAM_SPECIAL_FIELDS.includes(f));
  }

  /** 改单改前的下游客户明细快照 */
  function changeDownstreamBefore(ch: AdOrderChange): any {
    return parseSnapshotJson(ch.snapshotBefore).downstreamMediaPayables ?? null;
  }

  /** 改单改后的下游客户明细快照 */
  function changeDownstreamAfter(ch: AdOrderChange): any {
    return parseSnapshotJson(ch.snapshotAfter).downstreamMediaPayables ?? null;
  }

  /** 解析 before/after JSON 中的 status 字段为可读文字 */
  function getStatusLabelFromJson(json?: string): string {
    if (!json) return '';
    try {
      const obj = JSON.parse(json);
      if (obj.status != null) return getAdOrderStatusLabel(obj.status);
      return '';
    } catch {
      return json;
    }
  }

  /** 操作记录描述（解析 status + 驳回 remark） */
  function formatLogChange(log: any): string {
    const before = getStatusLabelFromJson(log.beforeValue);
    const after = getStatusLabelFromJson(log.afterValue);
    let text = '';
    if (before && after && before !== after) {
      text = `${before} → ${after}`;
    } else if (after && before !== after) {
      text = `→ ${after}`;
    } else if (before && before !== after) {
      text = before;
    }
    // 驳回原因（写入 afterValue.remark）
    if (log.afterValue) {
      try {
        const obj = JSON.parse(log.afterValue);
        if (obj.remark) {
          text = `${text}  原因：${obj.remark}`;
        }
      } catch {
        // ignore
      }
    }
    return text || '-';
  }

  /** 附件类型标签 */
  function attTypeLabel(type?: number): string {
    switch (type) {
      case 10:
        return '盖章排期';
      case 20:
        return '邮件截图';
      case 30:
        return '合同';
      case 40:
        return '补充协议';
      case 50:
        return '改单附件';
      case 60:
        return '邮件记录(eml)';
      default:
        return '其他';
    }
  }

  /** 上传附件（type: 10盖章排期 / 20邮件截图 / 40补充协议 / 60邮件记录(eml)） */
  async function handleUpload(type: number, opts: { file: any; onFinish: () => void; onError: () => void }) {
    uploading.value = true;
    try {
      // n-upload 的 custom-request 传入的 file 是 UploadFileInfo，原生 File 在 .file 属性里
      const rawFile = opts.file.file as File;
      await uploadAdOrderAttachment(orderId, type, rawFile);
      message.success('上传成功');
      opts.onFinish();
      await fetchDetail();
    } catch (e) {
      message.error((e as Error).message || '上传失败');
      opts.onError();
    } finally {
      uploading.value = false;
    }
  }

  /** 删除附件 */
  async function handleDeleteAttachment(attachmentId: string) {
    try {
      await deleteAdOrderAttachment(orderId, attachmentId);
      message.success('删除成功');
      await fetchDetail();
    } catch (e) {
      message.error((e as Error).message || '删除失败');
    }
  }

  /** 邮件记录(eml)预览：浏览器无法直接渲染 eml，由服务端解析后弹窗展示 */
  const emlPreviewVisible = ref(false);
  const emlPreviewLoading = ref(false);
  const emlPreviewData = ref<AdEmlPreview | null>(null);

  /** 附件预览 */
  async function handlePreviewAtt(att: AdOrderAttachment) {
    // 邮件记录(eml)：服务端解析后弹窗展示
    if (att.type === 60) {
      emlPreviewData.value = null;
      emlPreviewVisible.value = true;
      emlPreviewLoading.value = true;
      try {
        emlPreviewData.value = await previewAdOrderEmlAttachment(detail.value!.order.id, att.id);
      } catch (e) {
        message.error((e as Error).message || '邮件解析失败');
        emlPreviewVisible.value = false;
      } finally {
        emlPreviewLoading.value = false;
      }
      return;
    }
    const previewUrl = `/attachment/preview/${att.fileUrl}?userId=${userStore.userInfo?.id || ''}`;
    window.open(previewUrl, '_blank');
  }

  /** 附件下载 */
  function handleDownloadAtt(att: any) {
    const downloadUrl = `/attachment/download/${att.fileUrl}?userId=${userStore.userInfo?.id || ''}`;
    const a = document.createElement('a');
    a.href = downloadUrl;
    a.download = att.fileName || 'attachment';
    a.target = '_blank';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
  }

  function goBack() {
    router.push({ name: AdvertisingRouteEnum.ADVERTISING_ORDER });
  }

  /** 新 tab 打开关联合同详情 */
  function openContractDetail() {
    const contractId = detail.value?.contractId;
    if (!contractId) return;
    const { href } = router.resolve({
      name: AdvertisingRouteEnum.ADVERTISING_CONTRACT_DETAIL,
      params: { id: contractId },
    });
    window.open(href, '_blank');
  }

  function openModal(type: 'approve' | 'reject' | 'void' | 'forceArchive') {
    actionModal.type = type;
    actionModal.remark = '';
    actionModal.badDebt = null;
    actionModal.show = true;
  }
  function closeModal() {
    actionModal.show = false;
  }

  async function handleActionConfirm() {
    // 驳回时备注必填
    if (actionModal.type === 'reject' && !actionModal.remark.trim()) {
      message.warning('驳回时必须填写原因');
      return;
    }
    try {
      switch (actionModal.type) {
        case 'approve':
          await approveAdOrder(orderId, { action: 'APPROVE', remark: actionModal.remark });
          break;
        case 'reject':
          await approveAdOrder(orderId, { action: 'REJECT', remark: actionModal.remark });
          break;
        case 'void':
          await voidAdOrder(orderId, { reason: actionModal.remark });
          break;
        case 'forceArchive':
          await forceArchiveAdOrder(orderId, { badDebtAmount: actionModal.badDebt ?? undefined });
          break;
        default:
          break;
      }
      message.success(t('advertising.common.operateSuccess'));
      actionModal.show = false;
      await fetchDetail();
    } catch (e) {
      message.error((e as Error).message || '操作失败');
    }
  }

  async function handleSubmit() {
    try {
      await submitAdOrder(orderId);
      message.success(t('advertising.common.operateSuccess'));
      await fetchDetail();
    } catch (e) {
      message.error((e as Error).message || '操作失败');
    }
  }
  async function handleConfirmExecute() {
    try {
      await confirmExecuteAdOrder(orderId);
      message.success(t('advertising.common.operateSuccess'));
      await fetchDetail();
    } catch (e) {
      message.error((e as Error).message || '操作失败');
    }
  }

  onMounted(async () => {
    await Promise.all([
      fetchDetail(),
      loadUserMap(),
      loadEntityNames(),
      loadDownstreamMediaNames(),
      loadUpstreamAgentNames(),
      loadIndustryDict(),
    ]);
  });
</script>

<style scoped>
  .advertising-page {
    overflow-y: auto;
    padding: 16px;
    height: calc(100vh - 64px);
  }
  .before-value {
    color: #999999;
    word-break: break-all;
  }
  .after-value {
    color: #18a058;
    word-break: break-all;
  }
  .eml-preview-frame {
    width: 100%;
    height: 460px;
    margin-top: 12px;
    border: 1px solid var(--text-n5);
    border-radius: 4px;
  }
  .eml-preview-text {
    max-height: 460px;
    margin-top: 12px;
    overflow: auto;
    white-space: pre-wrap;
    word-break: break-all;
  }
</style>

<style scoped>
  .action-modal-label {
    margin-bottom: 4px;
    font-size: 12px;
    color: var(--text-n2);
  }
  .action-modal-label .required-mark {
    margin-left: 2px;
    color: var(--error-red);
  }
  .log-header {
    margin-right: 12px;
    font-weight: 600;
  }
  .log-operator {
    margin-left: 4px;
    font-size: 12px;
    color: var(--text-n3);
  }
  .log-content {
    margin-top: 4px;
    font-size: 12px;
    color: var(--text-n2);
  }
  .payable-card {
    margin: 0 0 12px 12px;
    padding: 14px 16px 4px;
    border: 1px solid var(--border-color);
    border-left: 3px solid var(--primary-color, #18a058);
    border-radius: 6px;
    background: var(--card-color);
  }
  .payable-card-title {
    display: flex;
    align-items: center;
    margin-bottom: 10px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-n1);
  }
  .payable-card-index {
    display: inline-flex;
    justify-content: center;
    align-items: center;
    margin-right: 8px;
    width: 20px;
    height: 20px;
    font-size: 12px;
    font-weight: 600;
    border-radius: 50%;
    color: #ffffff;
    background: var(--primary-color, #18a058);
    flex-shrink: 0;
  }
  .payable-card-name {
    padding-left: 4px;
  }
  .payable-subtitle-divider :deep(.n-divider__title) {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-n2, #606266);
    letter-spacing: 0.5px;
  }
  .payable-subtitle {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-n2, #606266);
  }
</style>
