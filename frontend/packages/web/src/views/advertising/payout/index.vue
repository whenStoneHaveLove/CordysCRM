<template>
  <div class="advertising-page">
    <n-card :bordered="false" class="search-card">
      <n-space align="end" wrap>
        <n-input
          v-model:value="searchForm.keyword"
          placeholder="付款单号/订单号"
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <n-select
          v-model:value="searchForm.status"
          :options="statusOptions"
          placeholder="状态"
          clearable
          style="width: 140px"
        />
        <n-select
          v-model:value="searchForm.type"
          :options="typeOptions"
          placeholder="类型"
          clearable
          style="width: 140px"
        />
        <n-select
          v-model:value="searchForm.billType"
          :options="billTypeOptions"
          placeholder="付款单类型"
          clearable
          style="width: 160px"
        />
        <n-select
          v-model:value="searchForm.downstreamMediaId"
          :options="allMediaOptions"
          :loading="mediaListLoading"
          placeholder="下游客户"
          clearable
          filterable
          style="width: 180px"
          @focus="loadAllMedia"
        />
        <n-button type="primary" @click="handleSearch">查询</n-button>
        <n-button @click="handleReset">重置</n-button>
        <n-button v-permission="['AD_PAYOUT:CREATE']" type="primary" @click="openCreate">新建付款</n-button>
      </n-space>
    </n-card>

    <n-card :bordered="false" class="mt-4">
      <n-data-table
        :columns="columns"
        :data="list"
        :loading="loading"
        :pagination="pagination"
        :row-key="(row: any) => row.id"
        :scroll-x="1800"
        remote
      />
    </n-card>

    <!-- 新建/编辑弹窗 -->
    <n-modal v-model:show="showModal" :title="modalTitle" preset="card" style="width: 880px">
      <n-form ref="formRef" :model="form" label-placement="left" :label-width="100">
        <n-form-item label="付款单类型">
          <n-select v-model:value="form.billType" :options="billTypeOptions" @update:value="onBillTypeChange" />
        </n-form-item>

        <!-- 订单类型：必须选择关联订单 -->
        <n-form-item v-if="isOrderBill" label="关联订单" path="orderId">
          <n-select
            v-model:value="form.orderId"
            filterable
            clearable
            :loading="orderLoading"
            :options="orderOptions"
            placeholder="选择订单"
            @focus="loadOrders"
            @update:value="onOrderChange"
          />
        </n-form-item>
        <n-form-item label="付款金额" path="amount">
          <n-input-number
            v-model:value="form.amount"
            :min="0"
            :precision="2"
            style="width: 100%"
            :placeholder="isOrderBill ? '剩余应付自动带出' : '请输入付款金额'"
          />
        </n-form-item>
        <n-form-item label="付款时间">
          <n-date-picker v-model:value="form.paymentTime" type="date" style="width: 100%" />
        </n-form-item>
        <n-form-item label="类型">
          <n-select v-model:value="form.type" :options="typeOptions" />
        </n-form-item>

        <!-- 非订单类型：手动选择下游客户 + 账户二级联动（仅一条明细） -->
        <template v-if="!isOrderBill">
          <n-form-item label="下游客户">
            <n-select
              v-model:value="manualMediaId"
              filterable
              clearable
              :loading="mediaListLoading"
              :options="allMediaOptions"
              placeholder="请选择下游客户"
              @focus="loadAllMedia"
              @update:value="onManualMediaChange"
            />
          </n-form-item>
          <template v-if="manualMediaId">
            <n-divider title-placement="center" class="media-divider"> 客户信息与收款账户 </n-divider>
            <div class="media-cards">
              <div class="media-card">
                <div class="media-card-header">
                  <span class="media-card-index">1</span>
                  <span class="media-card-name">{{ manualMediaName || manualMediaId }}</span>
                </div>
                <n-descriptions :column="2" size="small" bordered label-placement="left" :label-width="92">
                  <n-descriptions-item label="本次付款">¥{{ fmtMoney(form.amount) }}</n-descriptions-item>
                  <n-descriptions-item label="账户信息">
                    <n-select
                      v-model:value="manualAccountId"
                      filterable
                      clearable
                      :loading="accountLoading"
                      :options="manualAccountOptions"
                      placeholder="请选择收款账户"
                    />
                  </n-descriptions-item>
                </n-descriptions>
              </div>
            </div>
          </template>
        </template>

        <!-- 各下游客户返点与本次付款明细（订单类型） -->
        <template v-if="isOrderBill && mediaOptions.length > 0">
          <n-divider title-placement="center" class="media-divider"> 各下游客户返点信息与本次付款 </n-divider>
          <div class="media-cards">
            <div v-for="(m, idx) in mediaOptions" :key="m.mediaId || m.id" class="media-card">
              <div class="media-card-header">
                <span class="media-card-index">{{ idx + 1 }}</span>
                <span class="media-card-name">{{ m.mediaName || m.mediaId }}</span>
              </div>
              <n-descriptions :column="3" size="small" bordered label-placement="left" :label-width="92">
                <n-descriptions-item label="应付">¥{{ fmtMoney(m.payableAmount) }}</n-descriptions-item>
                <n-descriptions-item label="不记返">¥{{ fmtMoney(m.noRebateAmount) }}</n-descriptions-item>
                <n-descriptions-item label="实际应付">¥{{ fmtMoney(m.actualPayable) }}</n-descriptions-item>
                <n-descriptions-item label="返点方式">{{ rebateModeLabel(m.rebateMode) }}</n-descriptions-item>
                <n-descriptions-item label="返点值">{{ fmtRebateValue(m) }}</n-descriptions-item>
                <n-descriptions-item label="返点金额">¥{{ fmtMoney(m.rebateAmount) }}</n-descriptions-item>
                <n-descriptions-item label="累计已付">¥{{ fmtMoney(m.paidAmount) }}</n-descriptions-item>
                <n-descriptions-item label="剩余应付">¥{{ fmtMoney(remainingOf(m)) }}</n-descriptions-item>
                <n-descriptions-item v-if="isOrderBill" label="本次付款">
                  <n-input-number
                    v-model:value="mediaPaidDraft[m.mediaId || m.id || '']"
                    :min="0"
                    :precision="2"
                    style="width: 100%"
                    placeholder="0.00"
                    @update:value="recalcAmount"
                  />
                </n-descriptions-item>
                <n-descriptions-item label="账户信息" :span="3">
                  <n-select
                    v-model:value="mediaAccountDraft[m.mediaId || m.id || '']"
                    filterable
                    clearable
                    :options="accountOptionsOf(m)"
                    placeholder="选择收款账户"
                  />
                </n-descriptions-item>
              </n-descriptions>
            </div>
            <div class="media-summary">
              已填本次付款合计：<span class="summary-amount">¥{{ fmtMoney(currentPaidTotal) }}</span>
            </div>
          </div>
        </template>

        <n-form-item label="备注" class="mt-12">
          <n-input v-model:value="form.remark" type="textarea" :rows="2" placeholder="备注" />
        </n-form-item>

        <n-form-item label="发票号" class="mt-12">
          <n-input v-model:value="form.invoiceNo" placeholder="请输入发票号码（选填）" clearable />
        </n-form-item>

        <n-form-item label="发票" class="mt-12">
          <div class="w-full">
            <!-- 已上传：展示文件名 + 预览/下载/删除 -->
            <div v-if="invoiceFile" class="invoice-box">
              <span class="invoice-name" :title="invoiceFile.name">{{ invoiceFile.name }}</span>
              <n-space :size="4">
                <n-button size="tiny" quaternary type="primary" @click="previewInvoice(invoiceFile)">预览</n-button>
                <n-button size="tiny" quaternary @click="downloadInvoice(invoiceFile)">下载</n-button>
                <n-button size="tiny" quaternary type="error" @click="removeInvoice">删除</n-button>
              </n-space>
            </div>
            <!-- 未上传：选择文件 -->
            <template v-else>
              <input
                ref="invoiceInputRef"
                type="file"
                accept="image/*,application/pdf"
                style="display: none"
                @change="onInvoiceChange"
              />
              <n-space align="center" :size="8">
                <n-button size="small" :loading="invoiceUploading" @click="invoiceInputRef?.click()">
                  {{ invoiceUploading ? '上传中…' : '选择发票文件' }}
                </n-button>
                <span class="text-12 text-gray-400">支持图片（png/jpg 等）与 PDF，单文件，不超过 20MB</span>
              </n-space>
            </template>
          </div>
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button @click="showModal = false">取消</n-button>
          <n-button
            v-permission="[editId ? 'AD_PAYOUT:UPDATE' : 'AD_PAYOUT:CREATE']"
            type="primary"
            :loading="saving"
            @click="handleSave"
            >保存</n-button
          >
          <n-button
            v-permission="[editId ? 'AD_PAYOUT:UPDATE' : 'AD_PAYOUT:CREATE']"
            type="info"
            :loading="submitting"
            @click="handleSubmitModal"
            >提交</n-button
          >
        </n-space>
      </template>
    </n-modal>

    <!-- 审核弹窗 -->
    <n-modal v-model:show="showApprove" preset="card" title="审批" style="width: 480px">
      <n-space vertical>
        <div>
          <div class="action-modal-label">审批备注</div>
          <n-input v-model:value="approveRemark" type="textarea" :rows="3" placeholder="请输入审批备注" />
        </div>
      </n-space>
      <template #footer>
        <n-space justify="end">
          <n-button @click="showApprove = false">取消</n-button>
          <n-button v-permission="['AD_PAYOUT:APPROVE']" type="success" :loading="saving" @click="doApprove('APPROVE')"
            >通过</n-button
          >
          <n-button v-permission="['AD_PAYOUT:APPROVE']" type="error" :loading="saving" @click="doApprove('REJECT')"
            >驳回</n-button
          >
        </n-space>
      </template>
    </n-modal>

    <!-- 付款弹窗（待付款 → 已付款，需 AD_PAYOUT:PAY 权限） -->
    <n-modal v-model:show="showPay" preset="card" title="付款" style="width: 480px">
      <n-space vertical>
        <div>
          <div class="action-modal-label">付款备注</div>
          <n-input v-model:value="payRemark" type="textarea" :rows="3" placeholder="请输入付款备注" />
        </div>
      </n-space>
      <template #footer>
        <n-space justify="end">
          <n-button @click="showPay = false">取消</n-button>
          <n-button v-permission="['AD_PAYOUT:PAY']" :loading="paying" @click="doPayReject">拒付</n-button>
          <n-button v-permission="['AD_PAYOUT:PAY']" type="primary" :loading="paying" @click="doPay">付款</n-button>
        </n-space>
      </template>
    </n-modal>

    <!-- 详情弹窗 -->
    <n-modal v-model:show="showDetail" preset="card" title="付款单详情" style="width: 760px">
      <n-spin :show="detailLoading">
        <n-descriptions label-placement="left" :column="2" bordered size="small">
          <n-descriptions-item label="付款单号">{{ detail.paymentNo || '-' }}</n-descriptions-item>
          <n-descriptions-item label="付款单类型">{{
            detail.billTypeLabel || getAdPayoutBillTypeLabel(detail.billType)
          }}</n-descriptions-item>
          <n-descriptions-item label="付款金额">¥{{ detail.amount ?? 0 }}</n-descriptions-item>
          <n-descriptions-item label="付款时间">{{ fmtDate(detail.paymentTime) }}</n-descriptions-item>
          <n-descriptions-item label="类型">{{ detail.typeLabel || '-' }}</n-descriptions-item>
          <n-descriptions-item label="状态">{{ detail.statusLabel || '-' }}</n-descriptions-item>
          <n-descriptions-item label="备注">{{ detail.remark || '-' }}</n-descriptions-item>
        </n-descriptions>

        <n-divider title-placement="left">发票</n-divider>
        <n-descriptions label-placement="left" :column="2" bordered size="small">
          <n-descriptions-item label="发票号">{{ detail.invoice?.invoiceNo || '-' }}</n-descriptions-item>
          <n-descriptions-item label="发票">
            <div v-if="detail.invoice?.fileUrl" class="flex items-center gap-8">
              <span class="max-w-[320px] truncate" :title="detail.invoice.fileName">{{
                detail.invoice.fileName || detail.invoice.fileUrl
              }}</span>
              <n-space :size="4">
                <n-button size="tiny" quaternary type="primary" @click="previewInvoice(detail.invoice)">预览</n-button>
                <n-button size="tiny" quaternary @click="downloadInvoice(detail.invoice)">下载</n-button>
              </n-space>
            </div>
            <template v-else>-</template>
          </n-descriptions-item>
        </n-descriptions>

        <n-divider title-placement="left">审计信息</n-divider>
        <n-descriptions label-placement="left" :column="2" bordered size="small">
          <n-descriptions-item label="创建人">{{ getUserName(detail.createUser) }}</n-descriptions-item>
          <n-descriptions-item label="创建时间">{{ fmtDateTime(detail.createTime) }}</n-descriptions-item>
          <n-descriptions-item label="修改人">{{ getUserName(detail.updateUser) }}</n-descriptions-item>
          <n-descriptions-item label="修改时间">{{ fmtDateTime(detail.updateTime) }}</n-descriptions-item>
          <n-descriptions-item label="审批人">{{ getUserName(detail.approveUser) }}</n-descriptions-item>
          <n-descriptions-item label="审批时间">{{ fmtDateTime(detail.approveTime) }}</n-descriptions-item>
          <n-descriptions-item label="审批备注" :span="2">{{ detail.approveRemark || '-' }}</n-descriptions-item>
          <n-descriptions-item label="付款人">{{ getUserName(detail.payUser) }}</n-descriptions-item>
          <n-descriptions-item label="付款时间">{{ fmtDateTime(detail.payTime) }}</n-descriptions-item>
          <n-descriptions-item label="付款备注" :span="2">{{ detail.payRemark || '-' }}</n-descriptions-item>
        </n-descriptions>

        <template v-if="detail.billType !== 20 && detail.orderId">
          <n-divider title-placement="left">关联订单</n-divider>
          <n-descriptions label-placement="left" :column="2" bordered size="small">
            <n-descriptions-item label="订单编号">
              <n-button text type="primary" @click="goOrderDetail(detail.orderId)">{{
                detail.orderNo || '-'
              }}</n-button>
            </n-descriptions-item>
            <n-descriptions-item label="订单名称">{{ detail.orderName || '-' }}</n-descriptions-item>
          </n-descriptions>
        </template>

        <template v-if="detail.billType !== 20 && detail.contracts && detail.contracts.length">
          <n-divider title-placement="left">关联合同</n-divider>
          <n-descriptions label-placement="left" :column="2" bordered size="small">
            <n-descriptions-item v-for="c in detail.contracts" :key="`no-${c.id}`" label="合同编号">
              <n-button text type="primary" @click="goContractDetail(c.id)">{{ c.contractNo || '-' }}</n-button>
            </n-descriptions-item>
            <n-descriptions-item v-for="c in detail.contracts" :key="`name-${c.id}`" label="合同名称">
              {{ c.contractName || '-' }}
            </n-descriptions-item>
          </n-descriptions>
        </template>

        <!-- 各下游客户付款返点明细 -->
        <n-divider title-placement="left">各下游客户付款返点明细</n-divider>
        <n-table
          v-if="detail.mediaDetails && detail.mediaDetails.length"
          :bordered="true"
          size="small"
          :single-line="false"
        >
          <thead>
            <tr>
              <th style="width: 60px">序号</th>
              <th>下游客户</th>
              <th v-if="!isNonOrderBill" style="width: 100px">应付</th>
              <th v-if="!isNonOrderBill" style="width: 100px">不记返</th>
              <th v-if="!isNonOrderBill" style="width: 100px">返点方式</th>
              <th v-if="!isNonOrderBill" style="width: 90px">返点值</th>
              <th v-if="!isNonOrderBill" style="width: 100px">返点金额</th>
              <th v-if="!isNonOrderBill" style="width: 100px">实际应付</th>
              <th v-if="!isNonOrderBill" style="width: 100px">累计已付</th>
              <th style="width: 110px">本次付款</th>
              <th style="width: 200px">收款账户</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(m, idx) in detail.mediaDetails" :key="m.mediaId || m.orderDownstreamMediaId || idx">
              <td>{{ idx + 1 }}</td>
              <td>{{ m.mediaName || m.mediaId || '-' }}</td>
              <td v-if="!isNonOrderBill">¥{{ fmtMoney(m.payableAmount) }}</td>
              <td v-if="!isNonOrderBill">¥{{ fmtMoney(m.noRebateAmount) }}</td>
              <td v-if="!isNonOrderBill">{{ rebateModeLabel(m.rebateMode) }}</td>
              <td v-if="!isNonOrderBill">{{ fmtDetailRebateValue(m) }}</td>
              <td v-if="!isNonOrderBill">¥{{ fmtMoney(m.rebateAmount) }}</td>
              <td v-if="!isNonOrderBill">¥{{ fmtMoney(m.actualPayable) }}</td>
              <td v-if="!isNonOrderBill">¥{{ fmtMoney(m.cumulativePaid) }}</td>
              <td>¥{{ fmtMoney(m.paidAmount) }}</td>
              <td>{{ formatAccount(m) }}</td>
            </tr>
          </tbody>
        </n-table>
        <n-empty v-else description="暂无各下游客户付款明细" />
      </n-spin>
      <template #footer>
        <n-space justify="end">
          <n-button @click="showDetail = false">关闭</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
  import { computed, h, onMounted, reactive, ref, resolveDirective, withDirectives } from 'vue';
  import { useRouter } from 'vue-router';
  import {
    NButton,
    NCard,
    NDataTable,
    NDatePicker,
    NDescriptions,
    NDescriptionsItem,
    NDivider,
    NEmpty,
    NForm,
    NFormItem,
    NInput,
    NInputNumber,
    NModal,
    NSelect,
    NSpace,
    NSpin,
    NTable,
    NTag,
    useMessage,
  } from 'naive-ui';

  import {
    AdOrderStatusEnum,
    AdPayoutBillTypeEnum,
    AdPayoutBillTypeOptions,
    AdPayoutStatusOptions,
    AdPayoutTypeOptions,
    getAdPayoutBillTypeLabel,
    getAdPayoutStatusLabel,
    getAdPayoutTypeLabel,
  } from '@lib/shared/enums/advertisingEnum';
  import { useI18n } from '@lib/shared/hooks/useI18n';
  import type {
    AdPayoutDetail,
    AdPayoutInfo,
    AdPayoutMediaDetailItem,
    AdPayoutMediaOption,
    AdPayoutPageParams,
  } from '@lib/shared/models/advertising';

  import {
    approveAdPayout,
    createAdPayout,
    getAdDownstreamMediaAccounts,
    getAdDownstreamMediaPage,
    getAdOrderPage,
    getAdPayoutDetail,
    getAdPayoutMedia,
    getAdPayoutPage,
    getAdPayoutRemaining,
    payAdPayout,
    rejectPayAdPayout,
    submitAdPayout,
    updateAdPayout,
    uploadTempAttachment,
  } from '@/api/modules';

  import { AdvertisingRouteEnum } from '@/enums/routeEnum';

  import useUserMap from '../useUserMap';
  import { AD_SELECT_PAGE_PARAMS, fmtDate, fmtDateTime, toTimeStamp } from '../utils';
  import type { DataTableColumn } from 'naive-ui';

  const { t } = useI18n();
  const message = useMessage();
  const router = useRouter();
  const { loadUserMap, getUserName } = useUserMap();

  const permissionDirective = resolveDirective('permission');

  const statusOptions = AdPayoutStatusOptions;
  const typeOptions = AdPayoutTypeOptions;

  const loading = ref(false);
  const saving = ref(false);
  const submitting = ref(false);
  const list = ref<AdPayoutInfo[]>([]);
  const searchForm = reactive({
    keyword: '',
    status: null as number | null,
    billType: null as number | null,
    downstreamMediaId: null as string | null,
    type: null as number | null,
  });

  /* eslint-disable no-use-before-define */
  const pagination = reactive({
    page: 1,
    pageSize: 10,
    itemCount: 0,
    showSizePicker: true,
    pageSizes: [10, 20, 50],
    onUpdatePage: (page: number) => {
      pagination.page = page;
      fetchData();
    },
    onUpdatePageSize: (size: number) => {
      pagination.pageSize = size;
      pagination.page = 1;
      fetchData();
    },
  });
  /* eslint-enable no-use-before-define */

  async function fetchData() {
    loading.value = true;
    try {
      const params: AdPayoutPageParams = {
        current: pagination.page,
        pageSize: pagination.pageSize,
        keyword: searchForm.keyword || undefined,
        status: searchForm.status,
        billType: searchForm.billType,
        downstreamMediaId: searchForm.downstreamMediaId || undefined,
        type: searchForm.type,
      };
      const res = await getAdPayoutPage(params);
      list.value = res.list || [];
      pagination.itemCount = res.total || 0;
    } catch (e) {
      message.error((e as Error).message || '查询失败');
    } finally {
      loading.value = false;
    }
  }

  /* ========== 工具 ========== */
  function fmtMoney(v?: number | null): string {
    if (v === null || v === undefined) return '0.00';
    const n = Number(v);
    if (Number.isNaN(n)) return '0.00';
    return n.toFixed(2);
  }
  function rebateModeLabel(v?: number): string {
    if (v === 10) return '比例';
    if (v === 20) return '固定金额';
    return '-';
  }
  function fmtRebateValue(m: AdPayoutMediaOption): string {
    if (m.rebateMode === 10) return `${fmtMoney(m.rebateValue)}%`;
    if (m.rebateMode === 20) return `¥${fmtMoney(m.rebateValue)}`;
    return '-';
  }
  function fmtDetailRebateValue(m: AdPayoutMediaDetailItem): string {
    if (m.rebateMode === 10) return `${fmtMoney(m.rebateValue)}%`;
    if (m.rebateMode === 20) return `¥${fmtMoney(m.rebateValue)}`;
    return '-';
  }
  function remainingOf(m: AdPayoutMediaOption): number {
    const actual = Number(m.actualPayable ?? 0);
    const paid = Number(m.paidAmount ?? 0);
    const diff = actual - paid;
    return diff > 0 ? diff : 0;
  }
  function formatAccount(m: AdPayoutMediaDetailItem): string {
    if (!m.payeeName && !m.bankName && !m.bankAccount) return '-';
    const disabled = m.accountDisabled === 1 ? '（停用）' : '';
    return `${m.payeeName || ''} - ${m.bankName || ''} - ${m.bankAccount || ''}${disabled}`;
  }

  /* ========== 新建/编辑表单状态 ========== */
  interface PayoutForm {
    billType?: number;
    orderId?: string;
    amount?: number;
    paymentTime?: number | null;
    type?: number;
    mediaIds?: string[];
    remark?: string;
    invoiceNo?: string;
  }
  const form = reactive<PayoutForm>({
    billType: AdPayoutBillTypeEnum.ORDER,
    orderId: undefined,
    amount: undefined,
    paymentTime: null,
    type: 10,
    mediaIds: [],
    remark: undefined,
    invoiceNo: undefined,
  });

  /* ========== 发票（单文件） ========== */
  /** 发票本地文件（已上传/待上传） */
  interface InvoiceFile {
    /** 附件ID（上传成功后为附件id，等于 tempFileId） */
    fileId: string;
    /** 文件名 */
    name: string;
    /** 文件对象（用于本地预览新选择的文件） */
    file?: File;
    /** 是否本次新上传（新上传才需要后端从临时目录转存） */
    isNew?: boolean;
  }
  const invoiceFile = ref<InvoiceFile | null>(null);
  const invoiceInputRef = ref<HTMLInputElement | null>(null);
  const invoiceUploading = ref(false);
  /** 原发票是否被移除（编辑时删除） */
  const invoiceCleared = ref(false);

  function resetInvoice() {
    invoiceFile.value = null;
    invoiceCleared.value = false;
    invoiceUploading.value = false;
    if (invoiceInputRef.value) {
      invoiceInputRef.value.value = '';
    }
  }

  function removeInvoice() {
    invoiceFile.value = null;
    invoiceCleared.value = true;
    if (invoiceInputRef.value) {
      invoiceInputRef.value.value = '';
    }
  }

  async function onInvoiceChange(e: Event) {
    const input = e.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (file.size > 20 * 1024 * 1024) {
      message.warning('发票文件不能超过 20MB');
      input.value = '';
      return;
    }
    invoiceUploading.value = true;
    try {
      // 先上传临时文件，拿到 tempFileId（附件id 与之一致）
      const res: any = await uploadTempAttachment(file);
      const fileId = res?.data?.[0] || res?.data || '';
      if (!fileId) {
        throw new Error('上传返回异常');
      }
      invoiceFile.value = { fileId, name: file.name, file, isNew: true };
      invoiceCleared.value = false;
    } catch (err) {
      message.error((err as Error).message || '发票上传失败');
      input.value = '';
    } finally {
      invoiceUploading.value = false;
    }
  }

  /** 下载发票 */
  function downloadInvoice(inv?: { fileUrl?: string; fileName?: string } | InvoiceFile | null) {
    if (!inv) return;
    const url = (inv as any).fileUrl || (inv as any).fileId;
    if (!url) return;
    window.open(`/attachment/download/${url}`, '_blank');
  }

  /** 预览发票：图片直开新窗口；PDF 走附件预览接口（后端已支持 application/pdf inline）。 */
  function previewInvoice(inv?: { fileUrl?: string; fileName?: string } | InvoiceFile | null) {
    if (!inv) return;
    const url = (inv as any).fileUrl || (inv as any).fileId;
    if (!url) return;
    const name = (inv as any).fileName || (inv as any).name || '';
    // 本地新选文件优先用 blob 预览（无需等后端）
    const localFile = (inv as InvoiceFile).file;
    const target = localFile ? URL.createObjectURL(localFile) : `/attachment/preview/${url}`;
    if (localFile && !name.toLowerCase().endsWith('.pdf') && !/\.(png|jpe?g|gif|webp|bmp)$/i.test(name)) {
      // 非图片非pdf，退化为下载
      downloadInvoice(inv);
      return;
    }
    window.open(target, '_blank');
  }

  const billTypeOptions = AdPayoutBillTypeOptions;
  /** 是否为订单类型付款单（form 视角，编辑/新建弹窗用） */
  const isOrderBill = computed(() => form.billType !== AdPayoutBillTypeEnum.NON_ORDER);

  /* ========== 非订单类型：手动选择下游客户 + 账户二级联动 ========== */
  const manualMediaId = ref('');
  const manualMediaName = ref('');
  const manualAccountId = ref('');
  const allMediaOptions = ref<Array<{ label: string; value: string }>>([]);
  const manualAccountOptions = ref<Array<{ label: string; value: string }>>([]);
  const mediaListLoading = ref(false);
  const accountLoading = ref(false);
  const allMediaLoaded = ref(false);

  async function loadAllMedia() {
    if (allMediaLoaded.value) return;
    mediaListLoading.value = true;
    try {
      const res = await getAdDownstreamMediaPage({ ...AD_SELECT_PAGE_PARAMS });
      allMediaOptions.value = (res.list || []).map((it: any) => ({
        label: it.name || it.id,
        value: it.id,
      }));
      allMediaLoaded.value = true;
    } catch (e) {
      // ignore
    } finally {
      mediaListLoading.value = false;
    }
  }

  /** 选择下游客户后：加载其账户列表并默认选中第一条可用账户 */
  async function onManualMediaChange(mediaId: string) {
    manualAccountId.value = '';
    manualAccountOptions.value = [];
    manualMediaName.value = allMediaOptions.value.find((o) => o.value === mediaId)?.label || '';
    if (!mediaId) return;
    accountLoading.value = true;
    try {
      const accounts = (await getAdDownstreamMediaAccounts(mediaId)) || [];
      manualAccountOptions.value = (accounts as any[])
        .filter((a) => a.disabled !== 1)
        .map((a) => ({
          label: `${a.payeeName || ''} - ${a.bankName || ''} - ${a.bankAccount || ''}`,
          value: a.id || '',
        }));
      if (manualAccountOptions.value.length) {
        manualAccountId.value = manualAccountOptions.value[0].value;
      }
    } catch (e) {
      // ignore
    } finally {
      accountLoading.value = false;
    }
  }

  /* ========== 订单选择 + 下游客户返点信息 ========== */
  const orderLoading = ref(false);
  const orderOptions = ref<Array<{ label: string; value: string }>>([]);
  const mediaOptions = ref<AdPayoutMediaOption[]>([]);
  // 每客户本次付款草稿（key = mediaId || id）
  const mediaPaidDraft = reactive<Record<string, number>>({});
  // 每客户所选账户草稿（key = mediaId || id）
  const mediaAccountDraft = reactive<Record<string, string>>({});

  function resetMediaDraft() {
    Object.keys(mediaPaidDraft).forEach((k) => delete mediaPaidDraft[k]);
    Object.keys(mediaAccountDraft).forEach((k) => delete mediaAccountDraft[k]);
  }

  /** 切换付款单类型：清理另一类型的关联数据（金额/日期/类型/备注也一并清空，避免脏数据残留） */
  function onBillTypeChange() {
    form.amount = undefined;
    form.paymentTime = null;
    form.remark = undefined;
    if (isOrderBill.value) {
      manualMediaId.value = '';
      manualMediaName.value = '';
      manualAccountId.value = '';
      manualAccountOptions.value = [];
    } else {
      form.orderId = undefined;
      mediaOptions.value = [];
      resetMediaDraft();
    }
  }

  function accountOptionsOf(m: AdPayoutMediaOption) {
    const opts = (m.accountList || [])
      .filter((a) => a.disabled !== 1)
      .map((a) => ({
        label: `${a.payeeName || ''} - ${a.bankName || ''} - ${a.bankAccount || ''}`,
        value: a.id || '',
      }));
    return opts;
  }

  function firstAvailableAccountId(m: AdPayoutMediaOption): string {
    const acc = (m.accountList || []).find((a) => a.disabled !== 1);
    return acc?.id || '';
  }

  // 订单选择：一次性加载，前端本地过滤，避免远程搜索只取前 N 条导致搜不到
  const orderLoaded = ref(false);
  async function loadOrders() {
    if (orderLoaded.value) return;
    orderLoading.value = true;
    try {
      // 可建付款单的订单：待执行(45)/执行中(50)/结算中(80)，且付款状态不是已支付(20)
      const allowed = [AdOrderStatusEnum.PENDING_EXECUTE, AdOrderStatusEnum.EXECUTING, AdOrderStatusEnum.SETTLEMENT];
      const res = await getAdOrderPage({ ...AD_SELECT_PAGE_PARAMS, statusList: allowed });
      const orderList = (res.list || []).filter(
        (it: any) => allowed.includes(it.status) && it.mediaPaymentStatus !== 20
      );
      orderOptions.value = orderList.map((it: any) => ({
        label: [it.orderNo, it.orderName].filter(Boolean).join(' ') || it.id,
        value: it.id,
      }));
      orderLoaded.value = true;
    } catch (e) {
      // ignore
    } finally {
      orderLoading.value = false;
    }
  }

  function recalcAmount() {
    // 本次付款合计自动汇总到 form.amount
    const total = Object.values(mediaPaidDraft).reduce((sum, n) => sum + (Number(n) || 0), 0);
    if (total > 0) {
      form.amount = Number(total.toFixed(2));
    }
  }
  const currentPaidTotal = computed(() => Object.values(mediaPaidDraft).reduce((sum, n) => sum + (Number(n) || 0), 0));

  /* ========== 新建/编辑 ========== */
  const showModal = ref(false);
  const editId = ref('');
  const createdId = ref('');
  const modalTitle = computed(() => (editId.value ? '编辑付款单' : '新建付款单'));

  async function onOrderChange(orderId: string) {
    resetMediaDraft();
    mediaOptions.value = [];
    if (!orderId) {
      form.amount = undefined;
      return;
    }
    try {
      const remaining = await getAdPayoutRemaining(orderId);
      form.amount = Number(remaining ?? 0);
      const media = (await getAdPayoutMedia(orderId)) || [];
      mediaOptions.value = media as AdPayoutMediaOption[];
      // 新建模式：本次付款默认带出各客户的剩余应付 + 默认回带一条可用账户
      if (!editId.value) {
        mediaOptions.value.forEach((m) => {
          const key = m.mediaId || m.id || '';
          if (!key) return;
          mediaPaidDraft[key] = remainingOf(m);
          mediaAccountDraft[key] = firstAvailableAccountId(m);
        });
        recalcAmount();
      }
    } catch (e) {
      // ignore
    }
  }

  function resetForm() {
    form.billType = AdPayoutBillTypeEnum.ORDER;
    form.orderId = undefined;
    form.amount = undefined;
    form.paymentTime = null;
    form.type = 10;
    form.mediaIds = [];
    form.remark = undefined;
    form.invoiceNo = undefined;
    mediaOptions.value = [];
    resetMediaDraft();
    manualMediaId.value = '';
    manualMediaName.value = '';
    manualAccountId.value = '';
    manualAccountOptions.value = [];
    resetInvoice();
    editId.value = '';
  }

  function openCreate() {
    resetForm();
    orderOptions.value = [];
    orderLoaded.value = false;
    showModal.value = true;
  }

  async function openEdit(row: AdPayoutInfo) {
    editId.value = row.id!;
    showModal.value = true;
    resetMediaDraft();
    try {
      const res = await getAdPayoutDetail(row.id!);
      form.billType = res.billType ?? AdPayoutBillTypeEnum.ORDER;
      form.orderId = res.orderId;
      form.amount = res.amount;
      form.paymentTime = toTimeStamp(res.paymentTime);
      form.type = res.type ?? 10;
      form.remark = res.remark;
      form.invoiceNo = res.invoice?.invoiceNo || undefined;
      // 回填已保存的发票（非本次新上传，保存时不再传临时文件ID）
      if (res.invoice?.fileUrl) {
        invoiceFile.value = {
          fileId: res.invoice.fileUrl,
          name: res.invoice.fileName || res.invoice.fileUrl,
        };
      } else {
        invoiceFile.value = null;
      }
      invoiceCleared.value = false;
      // 非订单类型：回显手动选择的客户与账户
      if (!isOrderBill.value) {
        await loadAllMedia();
        const d = (res.mediaDetails || [])[0];
        if (d?.mediaId) {
          manualMediaId.value = d.mediaId;
          await onManualMediaChange(d.mediaId);
          manualAccountId.value = d.accountId || '';
        }
      }
      if (res.orderId) {
        orderOptions.value = [{ label: res.orderName || res.orderId, value: res.orderId }];
        const media = (await getAdPayoutMedia(res.orderId)) || [];
        mediaOptions.value = media as AdPayoutMediaOption[];
      }
      // 回填明细草稿
      const details = res.mediaDetails || [];
      details.forEach((d) => {
        const key = d.mediaId || '';
        if (!key) return;
        mediaPaidDraft[key] = Number(d.paidAmount ?? 0);
        mediaAccountDraft[key] =
          d.accountId || firstAvailableAccountId(mediaOptions.value.find((m) => (m.mediaId || m.id) === key) || {});
      });
    } catch (e) {
      message.error((e as Error).message || '加载失败');
    }
  }

  async function handleSave() {
    if (!form.amount || form.amount <= 0) {
      message.warning('付款金额必须大于0');
      return;
    }
    // 非订单类型：必须选择下游客户与收款账户，且仅一条明细（本次付款 = 付款金额）
    if (!isOrderBill.value) {
      if (!manualMediaId.value) {
        message.warning('请选择下游客户');
        return;
      }
      if (!manualAccountId.value) {
        message.warning('请选择收款账户');
        return;
      }
    } else if (!form.orderId) {
      message.warning('请选择关联订单');
      return;
    }
    saving.value = true;
    try {
      let mediaDetails: AdPayoutMediaDetailItem[];
      let mediaIds: string[];

      if (isOrderBill.value) {
        // 订单类型：明细由订单带出，可多客户
        mediaDetails = mediaOptions.value
          .map((m) => {
            const key = m.mediaId || m.id || '';
            const paid = Number(mediaPaidDraft[key] || 0);
            return {
              orderDownstreamMediaId: m.id,
              mediaId: m.mediaId,
              mediaName: m.mediaName,
              payableAmount: Number(m.payableAmount ?? 0),
              noRebateAmount: Number(m.noRebateAmount ?? 0),
              rebateMode: m.rebateMode,
              rebateValue: Number(m.rebateValue ?? 0),
              rebateAmount: Number(m.rebateAmount ?? 0),
              actualPayable: Number(m.actualPayable ?? 0),
              paidAmount: paid,
              accountId: mediaAccountDraft[key] || undefined,
            };
          })
          .filter((d) => d.mediaId);
        mediaIds = mediaOptions.value.map((m) => m.mediaId || m.id).filter(Boolean) as string[];
      } else {
        // 非订单类型：仅一条，本次付款 = 付款金额
        mediaDetails = [
          {
            mediaId: manualMediaId.value,
            mediaName: manualMediaName.value,
            paidAmount: Number(form.amount ?? 0),
            accountId: manualAccountId.value,
          },
        ];
        mediaIds = [manualMediaId.value];
      }

      const payload: any = {
        billType: form.billType,
        orderId: isOrderBill.value ? form.orderId : undefined,
        amount: form.amount,
        paymentTime: form.paymentTime,
        type: form.type,
        mediaIds,
        remark: form.remark,
        mediaDetails,
        invoiceNo: form.invoiceNo || undefined,
      };
      // 发票：本次新上传传临时文件ID（后端转存为正式附件）；删除原发票传 __CLEAR__；未变更不传
      if (invoiceCleared.value) {
        payload.invoiceTempFileId = '__CLEAR__';
      } else if (invoiceFile.value?.isNew && invoiceFile.value.fileId) {
        payload.invoiceTempFileId = invoiceFile.value.fileId;
        payload.invoiceFileName = invoiceFile.value.name;
      }
      if (editId.value) {
        payload.id = editId.value;
        await updateAdPayout(payload);
      } else {
        const res = await createAdPayout(payload);
        createdId.value = (res as any)?.id || '';
      }
      // 发票已转存为正式附件，标记为非新上传，避免重复保存时再次转存临时文件
      if (invoiceFile.value?.isNew) {
        invoiceFile.value.isNew = false;
      }
      invoiceCleared.value = false;
      message.success('保存成功');
      showModal.value = false;
      fetchData();
      return editId.value ? editId.value : createdId.value;
    } catch (e) {
      message.error((e as Error).message || '保存失败');
      return '';
    } finally {
      saving.value = false;
    }
  }

  /** 模态提交：先保存草稿，校验账户后提交（草稿→待审核）。 */
  async function handleSubmitModal() {
    if (!isOrderBill.value) {
      // 非订单类型：必须选择下游客户与收款账户
      if (!manualMediaId.value) {
        message.warning('请选择下游客户');
        return;
      }
      if (!manualAccountId.value) {
        message.warning('请选择收款账户后才能提交');
        return;
      }
    } else {
      if (mediaOptions.value.length === 0) {
        message.warning('请先选择关联订单');
        return;
      }
      const unselected = mediaOptions.value.filter((m) => {
        const key = m.mediaId || m.id || '';
        return !mediaAccountDraft[key];
      });
      if (unselected.length > 0) {
        message.warning('每个下游客户都必须选择收款账户后才能提交');
        return;
      }
    }
    submitting.value = true;
    try {
      const savedId = await handleSave();
      if (!savedId) return;
      await submitAdPayout(savedId);
      message.success('已提交');
      showModal.value = false;
      fetchData();
    } catch (e) {
      message.error((e as Error).message || '提交失败');
    } finally {
      submitting.value = false;
    }
  }

  /* ========== 提交 / 审核 ========== */
  async function handleSubmit(row: AdPayoutInfo) {
    try {
      await submitAdPayout(row.id!);
      message.success('已提交');
      fetchData();
    } catch (e) {
      message.error((e as Error).message || '提交失败');
    }
  }

  const showApprove = ref(false);
  const approveId = ref('');
  const approveRemark = ref('');
  function openApprove(row: AdPayoutInfo) {
    approveId.value = row.id!;
    approveRemark.value = '';
    showApprove.value = true;
  }
  async function doApprove(action: 'APPROVE' | 'REJECT') {
    saving.value = true;
    try {
      await approveAdPayout(approveId.value, { action, remark: approveRemark.value });
      message.success(action === 'APPROVE' ? '已通过' : '已驳回，已退回草稿');
      showApprove.value = false;
      fetchData();
    } catch (e) {
      message.error((e as Error).message || '操作失败');
    } finally {
      saving.value = false;
    }
  }

  /* ========== 付款（待付款 → 已付款） ========== */
  const showPay = ref(false);
  const payId = ref('');
  const payRemark = ref('');
  const paying = ref(false);
  function openPay(row: AdPayoutInfo) {
    payId.value = row.id!;
    payRemark.value = '';
    showPay.value = true;
  }
  async function doPay() {
    paying.value = true;
    try {
      await payAdPayout(payId.value, { payRemark: payRemark.value });
      message.success('付款成功');
      showPay.value = false;
      fetchData();
    } catch (e) {
      message.error((e as Error).message || '付款失败');
    } finally {
      paying.value = false;
    }
  }
  async function doPayReject() {
    paying.value = true;
    try {
      await rejectPayAdPayout(payId.value, { payRemark: payRemark.value });
      message.success('已拒付，付款单退回草稿');
      showPay.value = false;
      fetchData();
    } catch (e) {
      message.error((e as Error).message || '拒付失败');
    } finally {
      paying.value = false;
    }
  }

  function statusTagType(status?: number): 'success' | 'warning' | 'error' | 'info' | 'default' {
    switch (status) {
      case 0:
        return 'default';
      case 10:
        return 'warning';
      case 20:
        return 'info';
      case 30:
        return 'success';
      default:
        return 'default';
    }
  }

  /* ========== 详情 ========== */
  const showDetail = ref(false);
  const detailLoading = ref(false);
  const detail = reactive<AdPayoutDetail>({});
  /** 详情弹窗的付款单类型（独立 computed，避免 form 重置时误判） */
  const isNonOrderBill = computed(
    () => (detail.billType ?? AdPayoutBillTypeEnum.ORDER) === AdPayoutBillTypeEnum.NON_ORDER
  );
  async function openDetail(row: AdPayoutInfo) {
    showDetail.value = true;
    detailLoading.value = true;
    try {
      const res = await getAdPayoutDetail(row.id!);
      Object.assign(detail, res);
    } catch (e) {
      message.error((e as Error).message || '加载详情失败');
    } finally {
      detailLoading.value = false;
    }
  }
  function goOrderDetail(orderId?: string) {
    if (!orderId) return;
    const { href } = router.resolve({ name: AdvertisingRouteEnum.ADVERTISING_ORDER_DETAIL, params: { id: orderId } });
    window.open(href, '_blank');
  }
  function goContractDetail(contractId?: string) {
    if (!contractId) return;
    const { href } = router.resolve({
      name: AdvertisingRouteEnum.ADVERTISING_CONTRACT_DETAIL,
      params: { id: contractId },
    });
    window.open(href, '_blank');
  }
  const columns: DataTableColumn<AdPayoutInfo>[] = [
    { key: 'paymentNo', title: '付款单号', width: 150, ellipsis: { tooltip: true } },
    {
      key: 'billType',
      title: '付款单类型',
      width: 120,
      render: (row) => h('span', row.billTypeLabel || getAdPayoutBillTypeLabel(row.billType)),
    },
    {
      key: 'orderNo',
      title: '订单编号',
      width: 160,
      ellipsis: { tooltip: true },
      render: (row) => h('span', row.orderNo || '-'),
    },
    { key: 'orderName', title: '关联订单', width: 180, ellipsis: { tooltip: true } },
    {
      key: 'mediaNames',
      title: '下游客户',
      width: 180,
      ellipsis: { tooltip: true },
      render: (row) => h('span', row.mediaNames || '-'),
    },
    { key: 'amount', title: '付款金额', width: 120, render: (row) => h('span', `¥${row.amount ?? 0}`) },
    {
      key: 'status',
      title: '付款状态',
      width: 100,
      render: (row) =>
        h(NTag, { type: statusTagType(row.status) }, { default: () => getAdPayoutStatusLabel(row.status) }),
    },
    { key: 'createTime', title: '创建时间', width: 110, render: (row) => h('span', fmtDate(row.createTime)) },
    { key: 'payTime', title: '付款时间', width: 110, render: (row) => h('span', fmtDate(row.payTime)) },
    { key: 'payUser', title: '付款人', width: 110, render: (row) => h('span', getUserName(row.payUser)) },
    { key: 'type', title: '类型', width: 100, render: (row) => h('span', getAdPayoutTypeLabel(row.type)) },
    { key: 'approveUser', title: '审核人', width: 110, render: (row) => h('span', getUserName(row.approveUser)) },
    {
      key: 'action',
      title: '操作',
      width: 200,
      fixed: 'right' as const,
      render: (row) =>
        h(
          NSpace,
          { wrap: false },
          {
            default: () => {
              const actions: any[] = [];
              actions.push(h(NButton, { size: 'small', onClick: () => openDetail(row) }, { default: () => '详情' }));
              // 草稿：可编辑、可提交
              if (row.status === 0) {
                actions.push(
                  withDirectives(
                    h(
                      NButton,
                      { size: 'small', type: 'primary', onClick: () => openEdit(row) },
                      { default: () => '编辑' }
                    ),
                    [[permissionDirective, ['AD_PAYOUT:UPDATE']]]
                  ),
                  withDirectives(
                    h(
                      NButton,
                      { size: 'small', type: 'primary', onClick: () => handleSubmit(row) },
                      { default: () => '提交' }
                    ),
                    [[permissionDirective, ['AD_PAYOUT:UPDATE']]]
                  )
                );
              }
              // 待审核：审批
              if (row.status === 10) {
                actions.push(
                  withDirectives(
                    h(
                      NButton,
                      { size: 'small', type: 'success', onClick: () => openApprove(row) },
                      { default: () => '审批' }
                    ),
                    [[permissionDirective, ['AD_PAYOUT:APPROVE']]]
                  )
                );
              }
              // 待付款：付款（需独立权限点 AD_PAYOUT:PAY）
              if (row.status === 20) {
                actions.push(
                  withDirectives(
                    h(
                      NButton,
                      { size: 'small', type: 'primary', onClick: () => openPay(row) },
                      { default: () => '付款' }
                    ),
                    [[permissionDirective, ['AD_PAYOUT:PAY']]]
                  )
                );
              }
              // 已付款：只展示详情
              return actions;
            },
          }
        ),
    },
  ];

  function handleSearch() {
    pagination.page = 1;
    fetchData();
  }
  function handleReset() {
    searchForm.keyword = '';
    searchForm.status = null;
    searchForm.billType = null;
    searchForm.downstreamMediaId = null;
    searchForm.type = null;
    handleSearch();
  }

  function applyQuery() {
    const q = router.currentRoute.value.query;
    if (q.status != null && q.status !== '') searchForm.status = Number(q.status);
    if (q.billType != null && q.billType !== '') searchForm.billType = Number(q.billType);
    if (q.downstreamMediaId != null && q.downstreamMediaId !== '')
      searchForm.downstreamMediaId = String(q.downstreamMediaId);
    if (q.type != null && q.type !== '') searchForm.type = Number(q.type);
  }

  onMounted(() => {
    loadUserMap();
    loadAllMedia();
    applyQuery();
    fetchData();
  });
</script>

<style scoped>
  .advertising-page {
    padding: 16px;
  }
  .search-card {
    margin-bottom: 0;
  }
  .mt-4 {
    margin-top: 16px;
  }
  .mt-12 {
    margin-top: 12px;
  }
  .action-modal-label {
    margin-bottom: 4px;
    font-size: 12px;
    color: var(--text-n2);
  }
  .media-divider {
    color: var(--text-n2);
    font-weight: 600;
  }
  .media-divider :deep(.n-divider__title) {
    font-weight: 600;
    color: var(--text-n2);
  }
  .media-cards {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .media-card {
    border: 1px solid var(--border-color, #e5e7eb);
    border-left: 3px solid var(--primary-color);
    border-radius: 4px;
    padding: 10px 12px 6px;
    background: var(--card-color, #fafbfc);
  }
  .media-card-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }
  .media-card-index {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    border-radius: 50%;
    background: var(--primary-color);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    line-height: 1;
  }
  .media-card-name {
    font-weight: 600;
    color: var(--text-color);
    font-size: 13px;
  }
  .media-summary {
    text-align: right;
    font-size: 13px;
    color: var(--text-n2);
  }
  .summary-amount {
    color: var(--primary-color);
    font-weight: 600;
    margin-left: 4px;
  }
</style>
