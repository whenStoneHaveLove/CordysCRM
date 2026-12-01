<template>
  <div class="advertising-page">
    <n-card :bordered="false">
      <n-tabs v-model:value="activeTab" type="line">
        <n-tab-pane name="downstreamMedia" :tab="t('advertising.report.tab.downstreamMedia')" />
      </n-tabs>

      <n-space align="center" wrap class="filter-bar">
        <n-input
          v-model:value="searchForm.orderName"
          :placeholder="t('advertising.report.filter.orderName')"
          clearable
          style="width: 200px"
          @keyup.enter="onSearch"
        />
        <n-input
          v-model:value="searchForm.orderNo"
          :placeholder="t('advertising.report.filter.orderNo')"
          clearable
          style="width: 200px"
          @keyup.enter="onSearch"
        />
        <n-select
          v-model:value="searchForm.mediaPaymentStatus"
          :options="paymentStatusOptions"
          :placeholder="t('advertising.report.filter.paymentStatus')"
          clearable
          style="width: 160px"
        />
        <n-input
          v-model:value="searchForm.downstreamMediaName"
          :placeholder="t('advertising.report.filter.downstreamMediaName')"
          clearable
          style="width: 220px"
          @keyup.enter="onSearch"
        />
        <n-select
          v-model:value="searchForm.mediaTypeList"
          :options="mediaTypeOptions"
          :placeholder="t('advertising.report.filter.mediaType')"
          multiple
          clearable
          filterable
          style="width: 240px"
        />
        <n-date-picker
          v-model:value="yearValue"
          type="year"
          clearable
          :placeholder="t('advertising.report.filter.orderYear')"
          style="width: 160px"
        />
        <n-button type="primary" @click="onSearch">搜索</n-button>
        <n-button @click="onReset">重置</n-button>
        <n-button type="primary" ghost :loading="exporting" @click="onExport">
          {{ t('advertising.report.export') }}
        </n-button>
      </n-space>

      <n-data-table
        :columns="columns"
        :data="list"
        :loading="loading"
        :row-key="(row: any) => row.id"
        :pagination="pagination"
        remote
        :scroll-x="1900"
      />
    </n-card>
  </div>
</template>

<script setup lang="ts">
  import { h, onMounted, reactive, ref } from 'vue';
  import { NButton, NCard, NDataTable, NDatePicker, NInput, NSelect, NSpace, NTabPane, NTabs, NTag } from 'naive-ui';

  import { useI18n } from '@lib/shared/hooks/useI18n';
  import type { AdDownstreamReportRequest, AdDownstreamReportResponse } from '@lib/shared/models/advertising';

  import { exportAdDownstreamReport, getAdDictPage, getAdDownstreamReportPage } from '@/api/modules';

  import { AD_SELECT_PAGE_PARAMS, fmtAmount, fmtDate } from '../utils';
  import type { DataTableColumns } from 'naive-ui';

  const { t } = useI18n();

  const activeTab = ref('downstreamMedia');
  const loading = ref(false);
  const exporting = ref(false);
  const list = ref<AdDownstreamReportResponse[]>([]);
  const mediaTypeOptions = ref<{ label: string; value: string }[]>([]);
  const paymentStatusOptions = [
    { label: t('advertising.common.unpaid'), value: 0 },
    { label: t('advertising.common.partialPaid'), value: 10 },
    { label: t('advertising.common.paid'), value: 20 },
  ];

  const thisYear = new Date().getFullYear();
  const yearValue = ref<number | null>(new Date(thisYear, 0, 1).getTime());

  const searchForm = reactive({
    orderName: '' as string,
    orderNo: '' as string,
    mediaPaymentStatus: null as number | null,
    downstreamMediaName: '' as string,
    mediaTypeList: [] as string[],
  });

  /* eslint-disable no-use-before-define */
  const pagination = reactive({
    page: 1,
    pageSize: 10,
    itemCount: 0,
    pageSizes: [10, 20, 50],
    showSizePicker: true,
    onChange: (page: number) => {
      pagination.page = page;
      fetchData();
    },
    onUpdatePageSize: (pageSize: number) => {
      pagination.pageSize = pageSize;
      pagination.page = 1;
      fetchData();
    },
  });
  /* eslint-enable no-use-before-define */

  function rebateModeLabel(mode?: number): string {
    if (mode === 10) return t('advertising.report.rebateMode.ratio');
    if (mode === 20) return t('advertising.report.rebateMode.amount');
    return '-';
  }

  function paymentStatusLabel(status?: number | null): { type: 'success' | 'warning'; label: string } {
    if (status === 20) return { type: 'success', label: t('advertising.common.paid') };
    if (status === 10) return { type: 'warning', label: t('advertising.common.partialPaid') };
    return { type: 'warning', label: t('advertising.common.unpaid') };
  }

  function buildRequest(page = true): AdDownstreamReportRequest {
    return {
      ...(page ? { current: pagination.page, pageSize: pagination.pageSize } : {}),
      orderName: searchForm.orderName || undefined,
      orderNo: searchForm.orderNo || undefined,
      mediaPaymentStatus: searchForm.mediaPaymentStatus ?? undefined,
      downstreamMediaName: searchForm.downstreamMediaName || undefined,
      mediaTypeList: searchForm.mediaTypeList.length ? searchForm.mediaTypeList : undefined,
      year: yearValue.value ? new Date(yearValue.value).getFullYear() : undefined,
    };
  }

  const columns: DataTableColumns<AdDownstreamReportResponse> = [
    {
      title: t('advertising.report.column.deliveryStartDate'),
      key: 'deliveryStartDate',
      width: 130,
      render: (row) => fmtDate(row.deliveryStartDate),
    },
    { title: t('advertising.report.column.upstreamAgentName'), key: 'upstreamAgentName', width: 140 },
    { title: t('advertising.report.column.customerName'), key: 'customerName', width: 140 },
    { title: t('advertising.report.column.orderName'), key: 'orderName', width: 180, ellipsis: { tooltip: true } },
    { title: t('advertising.report.column.orderNo'), key: 'orderNo', width: 150 },
    {
      title: t('advertising.report.column.mediaPaymentStatus'),
      key: 'mediaPaymentStatus',
      width: 110,
      render: (row) => {
        const status = paymentStatusLabel(row.mediaPaymentStatus);
        return h(NTag, { type: status.type, bordered: false }, { default: () => status.label });
      },
    },
    { title: t('advertising.report.column.downstreamMediaName'), key: 'downstreamMediaName', width: 150 },
    {
      title: t('advertising.report.column.payableAmount'),
      key: 'payableAmount',
      width: 130,
      render: (row) => fmtAmount(row.payableAmount),
    },
    {
      title: t('advertising.report.column.noRebateAmount'),
      key: 'noRebateAmount',
      width: 130,
      render: (row) => fmtAmount(row.noRebateAmount),
    },
    {
      title: t('advertising.report.column.rebateMode'),
      key: 'rebateMode',
      width: 100,
      render: (row) => h('span', rebateModeLabel(row.rebateMode)),
    },
    {
      title: t('advertising.report.column.rebateValue'),
      key: 'rebateValue',
      width: 110,
      render: (row) => row.rebateValue ?? '-',
    },
    {
      title: t('advertising.report.column.rebateAmount'),
      key: 'rebateAmount',
      width: 130,
      render: (row) => fmtAmount(row.rebateAmount),
    },
    {
      title: t('advertising.report.column.actualPayable'),
      key: 'actualPayable',
      width: 140,
      render: (row) => h(NTag, { type: 'info', bordered: false }, { default: () => fmtAmount(row.actualPayable) }),
    },
    {
      title: t('advertising.report.column.cumulativePaid'),
      key: 'cumulativePaid',
      width: 130,
      render: (row) => fmtAmount(row.cumulativePaid),
    },
  ];

  async function fetchData() {
    loading.value = true;
    try {
      const res = await getAdDownstreamReportPage(buildRequest(true));
      list.value = res.list || [];
      pagination.itemCount = res.total || 0;
    } finally {
      loading.value = false;
    }
  }

  function onSearch() {
    pagination.page = 1;
    fetchData();
  }

  function onReset() {
    searchForm.orderName = '';
    searchForm.orderNo = '';
    searchForm.mediaPaymentStatus = null;
    searchForm.downstreamMediaName = '';
    searchForm.mediaTypeList = [];
    yearValue.value = null;
    onSearch();
  }

  async function loadMediaTypes() {
    const res: any = await getAdDictPage({ ...AD_SELECT_PAGE_PARAMS, dictCode: 'media_type' });
    mediaTypeOptions.value = (res?.list || []).map((it: any) => ({
      label: it.dictLabel || it.dictValue,
      value: it.dictValue,
    }));
  }

  async function onExport() {
    exporting.value = true;
    try {
      const headList = columns.map((c: any) => ({ key: c.key, title: String(c.title ?? c.key) }));
      const res: any = await exportAdDownstreamReport({ ...buildRequest(false), headList });
      const blob: Blob = res.data;
      if (!blob || blob.size === 0) {
        throw new Error('导出文件为空');
      }
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `下游客户报表_${Date.now()}.xlsx`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    } finally {
      exporting.value = false;
    }
  }

  onMounted(() => {
    loadMediaTypes();
    fetchData();
  });
</script>

<style scoped>
  .advertising-page {
    padding: 16px;
  }
  .filter-bar {
    margin: 12px 0 16px;
  }
</style>
