<template>
  <div>
    <div class="hero">
      <h1>找竞赛，一个地方就够了</h1>
      <p>{{ statsText }}</p>
      <div class="search">
        <el-icon :size="16" color="var(--ink-3)"><Search /></el-icon>
        <el-input v-model="query.q" placeholder="搜索竞赛名称、缩写、主办方…" borderless @keyup.enter="query.page = 1; fetchList()" />
        <el-button type="primary" round @click="query.page = 1; fetchList()">搜索</el-button>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="query.stage" placeholder="全部学段" clearable style="width:118px" @change="query.page = 1; fetchList()">
        <el-option v-for="s in stageOptions" :key="s" :label="s" :value="s" />
      </el-select>
      <el-select v-model="query.subject" placeholder="全部学科" clearable style="width:118px" @change="query.page = 1; fetchList()">
        <el-option v-for="s in subjectOptions" :key="s" :label="s" :value="s" />
      </el-select>
      <el-select v-model="query.tag" placeholder="全部标签" clearable style="width:132px" @change="query.page = 1; fetchList()">
        <el-option v-for="s in tagOptions" :key="s" :label="s" :value="s" />
      </el-select>
      <el-select v-model="query.level" placeholder="全部级别" clearable style="width:112px" @change="query.page = 1; fetchList()">
        <el-option v-for="s in ['国际','国家级','省级','市级','校级']" :key="s" :label="s" :value="s" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width:118px" @change="query.page = 1; fetchList()">
        <el-option v-for="s in ['报名中','进行中','未开始报名','已结束']" :key="s" :label="s" :value="s" />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="至"
        start-placeholder="报名截止起"
        end-placeholder="报名截止止"
        :shortcuts="shortcuts"
        style="width:270px"
        @change="onDateChange"
      />
      <span class="count">共 {{ total }} 场</span>
    </div>

    <div v-loading="loading" class="grid">
      <div v-for="c in items" :key="c.id" class="card" @click="$router.push(`/competitions/${c.id}`)">
        <div class="row">
          <el-tag :type="tagType(c.status)" effect="light" size="small">{{ c.status }}</el-tag>
          <span v-if="c.edition" class="edition">{{ c.edition }} 届</span>
          <span class="level">{{ c.level }}</span>
          <el-tag v-if="c.seriesCount > 1" size="small" effect="plain" round>含 {{ c.seriesCount }} 届</el-tag>
          <el-tag v-if="c.source === 'USER'" type="warning" effect="plain" size="small">社区共建</el-tag>
        </div>
        <h3>{{ c.name }} <span v-if="c.abbr" class="abbr">{{ c.abbr }}</span></h3>
        <div class="org"><el-icon :size="13"><User /></el-icon>{{ c.organizer }}</div>
        <div class="tags">
          <el-tag v-for="s in c.stages" :key="s" size="small" effect="plain">{{ s }}</el-tag>
          <el-tag v-for="s in c.subjects" :key="s" type="warning" size="small" effect="plain">{{ s }}</el-tag>
          <el-tag v-for="t in c.tags || []" :key="t" type="primary" size="small" effect="plain" round>{{ t }}</el-tag>
        </div>
        <div class="foot">
          <span><el-icon :size="13"><Calendar /></el-icon>{{ c.enrollStart || '?' }} ~ {{ c.enrollEnd || '?' }}</span>
          <span v-if="c.status === '报名中' && c.daysLeft !== null && c.daysLeft <= 30" class="days-left">
            <el-icon :size="13"><AlarmClock /></el-icon>剩 {{ c.daysLeft }} 天
          </span>
          <span class="right">
            <span><el-icon :size="13"><View /></el-icon>{{ c.views }}</span>
          </span>
        </div>
      </div>
    </div>
    <el-empty v-if="!loading && items.length === 0" description="没有符合条件的竞赛" />
    <div v-if="total > pageSize" class="pagebar">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="pageSize"
        :current-page="query.page"
        @current-change="onPageChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { Search, User, Calendar, View, AlarmClock } from '@element-plus/icons-vue';
import { client } from '../api/client';

const loading = ref(false);
const items = ref<any[]>([]);
const total = ref(0);
const pageSize = 12;
const stageOptions = ref<string[]>([]);
const subjectOptions = ref<string[]>([]);
const tagOptions = ref<string[]>([]);
const dateRange = ref<[string, string] | null>(null);
const statsText = ref('覆盖小学 / 初中 / 高中 / 大学各学段的赛事信息');

const query = reactive({
  q: '', stage: '', subject: '', tag: '', level: '', status: '',
  enrollEndAfter: '', enrollEndBefore: '', page: 1,
});

function onPageChange(p: number) {
  query.page = p;
  fetchList();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

/** 报名截止时间快捷区间（含历史回查） */
const shortcuts = [
  {
    text: '7 天内截止',
    value: () => { const s = new Date(), e = new Date(); e.setDate(e.getDate() + 7); return [s, e]; },
  },
  {
    text: '30 天内截止',
    value: () => { const s = new Date(), e = new Date(); e.setDate(e.getDate() + 30); return [s, e]; },
  },
  {
    text: '90 天内截止',
    value: () => { const s = new Date(), e = new Date(); e.setDate(e.getDate() + 90); return [s, e]; },
  },
  {
    text: '本月截止',
    value: () => { const s = new Date(), e = new Date(s.getFullYear(), s.getMonth() + 1, 0); return [s, e]; },
  },
  {
    text: '已截止（回查历史）',
    value: () => { const s = new Date(2000, 0, 1), e = new Date(); return [s, e]; },
  },
];

function onDateChange(val: [string, string] | null) {
  query.enrollEndAfter = val?.[0] || '';
  query.enrollEndBefore = val?.[1] || '';
  query.page = 1;
  fetchList();
}

function tagType(status: string) {
  return { 报名中: 'success', 进行中: 'primary', 未开始报名: 'warning', 已结束: 'info' }[status] || 'info';
}

async function fetchList() {
  loading.value = true;
  try {
    const params = Object.fromEntries(
      Object.entries(query).filter(([, v]) => v !== '' && v !== null && v !== undefined),
    );
    const { data } = await client.get('/competitions', { params: { ...params, pageSize } });
    items.value = data.items;
    total.value = data.total;
  } finally {
    loading.value = false;
  }
}

onMounted(async () => {
  fetchList();
  const { data: cats } = await client.get('/categories');
  stageOptions.value = cats.filter((c: any) => c.type === 'STAGE').map((c: any) => c.name);
  subjectOptions.value = cats.filter((c: any) => c.type === 'SUBJECT').map((c: any) => c.name);
  tagOptions.value = cats.filter((c: any) => c.type === 'TAG').map((c: any) => c.name);
  statsText.value = `${total.value} 个竞赛系列 · 覆盖小学至大学各学段 · 全部经人工审核后发布`;
});
</script>

<style scoped>
.hero { border-radius: 20px; color: #fff; padding: 40px 44px 36px; margin-bottom: 20px; background: var(--hero-bg); }
.hero h1 { font-size: 26px; margin-bottom: 8px; letter-spacing: -0.01em; }
.hero p { color: rgba(255, 255, 255, 0.82); margin-bottom: 22px; font-size: 14px; }
.search { display: flex; align-items: center; gap: 8px; max-width: 560px; background: var(--surface); border-radius: 14px; padding: 6px 6px 6px 16px; box-shadow: var(--shadow-lg); }
.filters { display: flex; gap: 10px; align-items: center; background: var(--surface); border: 1px solid var(--line); border-radius: 14px; padding: 10px 14px; margin-bottom: 20px; flex-wrap: wrap; }
.count { margin-left: auto; color: var(--ink-3); font-size: 12.5px; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(330px, 1fr)); gap: 18px; min-height: 200px; }
.card { background: var(--surface); border: 1px solid var(--line); border-radius: 16px; padding: 20px; display: flex; flex-direction: column; gap: 10px; cursor: pointer; transition: transform 0.18s, box-shadow 0.18s, border-color 0.18s; }
.card:hover { transform: translateY(-3px); box-shadow: var(--shadow-lg); border-color: var(--brand-border); }
.row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.edition { font-size: 11px; font-weight: 600; color: var(--brand); background: var(--brand-soft); border-radius: 5px; padding: 1px 6px; }
.level { color: var(--ink-3); font-size: 12px; }
h3 { font-size: 15.5px; line-height: 1.5; font-weight: 600; color: var(--ink); }
.abbr { font-size: 12px; color: var(--brand-deep); background: var(--brand-soft); border-radius: 6px; padding: 1px 7px; white-space: nowrap; }
.org { display: flex; align-items: center; gap: 5px; color: var(--ink-2); font-size: 12.5px; }
.tags { display: flex; flex-wrap: wrap; gap: 6px; }
.foot { display: flex; align-items: center; gap: 10px; margin-top: auto; padding-top: 12px; border-top: 1px solid var(--line-2); font-size: 12px; color: var(--ink-3); }
.foot span { display: inline-flex; align-items: center; gap: 4px; }
.days-left { color: var(--warn); font-weight: 600; }
.pagebar { display: flex; justify-content: center; margin-top: 22px; }
.foot .right { margin-left: auto; }
/* ═══════════ 手机端适配 ═══════════ */
@media (max-width: 768px) {
  .hero { padding: 24px 18px 22px; border-radius: 14px; }
  .hero h1 { font-size: 20px; }
  .hero p { font-size: 13px; margin-bottom: 14px; }
  .search { max-width: 100%; }
  .filters { padding: 8px 10px; }
  .filters :deep(.el-select) { flex: 1; min-width: 0; }
  .filters :deep(.el-select .el-select__wrapper) { width: 100%; }
  .filters :deep(.el-date-editor) { width: 100% !important; }
  .grid { grid-template-columns: 1fr; gap: 12px; }
  .card { padding: 16px; }
  .count { margin-left: 0; width: 100%; }
  .pagebar :deep(.el-pagination) { flex-wrap: wrap; row-gap: 6px; justify-content: center; }
  .pagebar :deep(.el-pagination__total) { display: none; }
  .pagebar :deep(.el-pager li) { min-width: 27px; }
}
</style>
