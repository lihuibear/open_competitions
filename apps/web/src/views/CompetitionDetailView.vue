<template>
  <div v-if="comp">
    <el-button text @click="$router.back()">
      <el-icon><ArrowLeft /></el-icon>&nbsp;返回列表
    </el-button>

    <div class="d-head">
      <div class="top">
        <h1>{{ comp.name }} <span v-if="comp.abbr" class="abbr">{{ comp.abbr }}</span></h1>
        <el-tag :type="tagType(comp.status)" size="large">{{ comp.status }}</el-tag>
      </div>
      <div class="sub">
        <el-tag v-if="comp.edition" size="small" type="primary" effect="dark">{{ comp.edition }} 届</el-tag>
        <el-tag size="small" effect="plain">{{ comp.level }}</el-tag>
        <el-tag size="small" :type="comp.source === 'USER' ? 'warning' : 'success'" effect="plain">
          {{ comp.source === 'USER' ? '社区共建' : '官方录入' }}
        </el-tag>
        <span><el-icon :size="13"><View /></el-icon>{{ comp.views }} 次浏览</span>
        <span v-if="comp.daysLeft !== null && comp.status === '报名中'">距报名截止 {{ comp.daysLeft }} 天</span>
        <el-button v-if="auth.isLoggedIn" size="small" style="margin-left:auto" @click="openCorrection">
          <el-icon><EditPen /></el-icon>&nbsp;信息有误？建议修改
        </el-button>
      </div>

      <!-- 届次切换：同系列历届 -->
      <div v-if="comp.editions && comp.editions.length > 1" class="editions">
        <span class="lab">历届：</span>
        <el-tag
          v-for="e in comp.editions"
          :key="e.id"
          :type="e.current ? 'primary' : 'info'"
          :effect="e.current ? 'dark' : 'plain'"
          size="small"
          class="ed"
          @click="!e.current && $router.replace(`/competitions/${e.id}`)"
        >
          {{ e.edition }} 届 · {{ e.status }}
        </el-tag>
      </div>
    </div>

    <el-row :gutter="18">
      <el-col :xs="24" :md="16">
        <el-card shadow="never">
          <template #header><b>基本信息</b></template>
          <el-descriptions :column="1" border size="default">
            <el-descriptions-item label="主办方">{{ comp.organizer }}</el-descriptions-item>
            <el-descriptions-item label="面向学段">
              <el-tag v-for="s in comp.stages" :key="s" size="small" style="margin-right:4px">{{ s }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="学科类别">
              <el-tag v-for="s in comp.subjects" :key="s" type="warning" size="small" effect="plain" style="margin-right:4px">{{ s }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item v-if="comp.tags?.length" label="标签">
              <el-tag v-for="t in comp.tags" :key="t" type="primary" size="small" effect="plain" round style="margin-right:4px">{{ t }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="报名时间">{{ comp.enrollStart || '—' }} ~ {{ comp.enrollEnd || '—' }}</el-descriptions-item>
            <el-descriptions-item label="比赛时间">{{ comp.compStart || '—' }} ~ {{ comp.compEnd || '—' }}</el-descriptions-item>
            <el-descriptions-item label="参赛对象">{{ comp.target || '—' }}</el-descriptions-item>
            <el-descriptions-item label="参赛费用">{{ comp.fee > 0 ? `￥${comp.fee}` : '免费' }}</el-descriptions-item>
            <el-descriptions-item label="奖项设置">{{ comp.awards || '—' }}</el-descriptions-item>
            <el-descriptions-item label="官网">
              <el-link type="primary" :href="comp.url" target="_blank">{{ comp.url }}</el-link>
            </el-descriptions-item>
          </el-descriptions>

          <template #footer><b>赛制说明</b>
            <p class="content">{{ comp.content }}</p>
          </template>
        </el-card>

        <!-- 修改历史（纠错采纳记录） -->
        <el-card v-if="comp.versions && comp.versions.length" shadow="never" style="margin-top:18px">
          <template #header><b><el-icon><Clock /></el-icon>&nbsp;修改历史（纠错采纳记录）</b></template>
          <el-table :data="comp.versions" size="small">
            <el-table-column label="字段" width="140">
              <template #default="{ row }">{{ FIELD_LABELS[row.field] || row.field }}</template>
            </el-table-column>
            <el-table-column label="修改前">
              <template #default="{ row }"><span class="old-v">{{ row.oldValue }}</span></template>
            </el-table-column>
            <el-table-column label="修改后">
              <template #default="{ row }"><span class="new-v">{{ row.newValue }}</span></template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="110" />
          </el-table>
        </el-card>

        <el-card shadow="never" style="margin-top:18px">
          <template #header><b>讨论区（{{ comp.comments.length }}）</b></template>

          <div v-if="auth.isLoggedIn" class="c-box">
            <el-input
              v-model="commentText"
              type="textarea"
              :rows="3"
              placeholder="说点什么…"
            />
            <div style="display:flex;gap:10px;margin-top:10px;align-items:center">
              <el-button type="primary" :loading="posting" @click="postComment">发表评论</el-button>
              <span class="hint">请友善交流，遵守社区规范</span>
            </div>

            <el-alert
              v-if="auditResult"
              class="audit-tip"
              :closable="true"
              :type="auditResult.status === 'blocked' ? 'error' : auditResult.status === 'pending' ? 'warning' : 'success'"
              :title="{
                approved: auditResult.maskedContent ? '评论已发布（部分内容已按社区规范处理）' : '评论已发布',
                pending: '评论已提交，审核通过后展示',
                blocked: '评论内容不符合社区规范，未发布，请修改后重试',
              }[auditResult.status]"
            />
          </div>
          <el-alert v-else type="info" :closable="false" style="margin-bottom:14px">
            <template #title>
              游客可浏览，<el-link type="primary" style="vertical-align:baseline" @click="$router.push('/login')">登录后</el-link>参与讨论
            </template>
          </el-alert>

          <div v-for="m in comp.comments" :key="m.id" class="comment">
            <span class="av">{{ m.nickname[0] }}</span>
            <div class="bd">
              <div class="hd">
                <b>{{ m.nickname }}</b><span>· {{ m.createdAt }}</span>
                <el-tag v-if="m.masked" size="small" type="warning" effect="plain">已打码</el-tag>
                <el-button link size="small" style="margin-left:auto;color:#9ca3af" @click="reportComment(m)">
                  <el-icon><Flag /></el-icon>&nbsp;举报
                </el-button>
              </div>
              <div class="ct">{{ m.content }}</div>
            </div>
          </div>
          <el-empty v-if="comp.comments.length === 0" description="暂无评论" :image-size="60" />
        </el-card>
      </el-col>

      <el-col :xs="24" :md="8">
        <el-card shadow="never">
          <template #header><b>数据说明</b></template>
          <p class="content">
            本条目{{ comp.source === 'USER' ? '由社区用户提交并经管理员审核后发布' : '由管理员录入' }}。
            同一竞赛的不同届次合并展示{{ comp.editions && comp.editions.length > 1 ? `（共 ${comp.editions.length} 届，可点击上方切换）` : '' }}，
            发现信息有误可提交纠错建议，经审核后自动更正并留存历史版本。
          </p>
        </el-card>
      </el-col>
    </el-row>

    <!-- 纠错弹窗 -->
    <el-dialog v-model="corVisible" title="信息有误？提交修改建议" width="480px">
      <p class="cor-comp">竞赛：{{ comp.name }}</p>
      <el-form label-position="top">
        <el-form-item label="要修正的字段 *" required>
          <el-select v-model="corForm.field" style="width:100%" @change="showOld">
            <el-option v-for="(label, key) in FIELD_LABELS" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="当前值">
          <el-input :model-value="corOldValue" readonly />
        </el-form-item>
        <el-form-item label="建议改为 *" required>
          <el-input v-model="corForm.newValue" :placeholder="corFieldKind === 'date' ? '2027-01-01' : corFieldKind === 'fee' ? '50' : '正确的内容'" />
        </el-form-item>
        <el-form-item label="依据（必填）">
          <el-input v-model="corForm.evidence" placeholder="来源链接或说明，如：官网 2026 年报名通知" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="corVisible = false">取消</el-button>
        <el-button type="primary" :loading="corPosting" @click="submitCorrection">提交纠错（待管理员审核）</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { ArrowLeft, View, EditPen, Clock, Flag } from '@element-plus/icons-vue';
import { client } from '../api/client';
import { useAuthStore } from '../stores/auth';

const FIELD_LABELS: Record<string, string> = {
  name: '竞赛名称', organizer: '主办方', url: '官网链接', signupUrl: '报名链接',
  enrollStart: '报名开始时间', enrollEnd: '报名截止时间', compStart: '比赛开始时间', compEnd: '比赛结束时间',
  fee: '参赛费用(元)', target: '参赛对象',
};

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const comp = ref<any>(null);
const commentText = ref('');
const posting = ref(false);
const auditResult = ref<any>(null);

const corVisible = ref(false);
const corPosting = ref(false);
const corForm = reactive({ field: 'enrollEnd', newValue: '', evidence: '' });
const corOldValue = ref('');

const corFieldKind = computed(() => {
  if (['enrollStart', 'enrollEnd', 'compStart', 'compEnd'].includes(corForm.field)) return 'date';
  if (corForm.field === 'fee') return 'fee';
  return 'text';
});

function tagType(status: string) {
  return { 报名中: 'success', 进行中: 'primary', 未开始报名: 'warning', 已结束: 'info' }[status] || 'info';
}

async function fetchDetail() {
  try {
    const { data } = await client.get(`/competitions/${route.params.id}`);
    comp.value = data;
  } catch (e: any) {
    if (e?.response?.status === 404) {
      router.replace({ name: 'not-found' });
      return;
    }
    throw e;
  }
}

function showOld() {
  const key = corForm.field as any;
  corOldValue.value = comp.value ? String(comp.value[key] ?? '') : '';
}

function openCorrection() {
  corForm.field = 'enrollEnd';
  corForm.newValue = '';
  corForm.evidence = '';
  showOld();
  corVisible.value = true;
}

async function submitCorrection() {
  if (!corForm.newValue) return ElMessage.warning('请填写建议内容');
  if (!corForm.evidence || corForm.evidence.length < 5) return ElMessage.warning('依据必填：请附来源链接或说明');
  corPosting.value = true;
  try {
    await client.post(`/competitions/${route.params.id}/corrections`, {
      field: corForm.field, newValue: corForm.newValue, evidence: corForm.evidence,
    });
    corVisible.value = false;
    ElMessage.success('纠错建议已提交，等待管理员审核（diff 对比后采纳）');
  } finally {
    corPosting.value = false;
  }
}

async function postComment() {
  if (!commentText.value.trim()) return;
  posting.value = true;
  try {
    const { data } = await client.post(`/competitions/${route.params.id}/comments`, { content: commentText.value });
    auditResult.value = data;
    if (data.status !== 'blocked') {
      commentText.value = '';
      await fetchDetail();
    }
  } finally {
    posting.value = false;
  }
}

async function reportComment(m: any) {
  const { data } = await client.post(`/comments/${m.id}/report`);
  ElMessage.success(
    data.autoHidden ? '该评论举报数达 3，已自动隐藏并进入人工复核' : `已收到举报（${data.reports}/3），达 3 条将自动隐藏`,
  );
}

watch(() => route.params.id, () => route.name === 'competition-detail' && fetchDetail());
onMounted(fetchDetail);
</script>

<style scoped>
.d-head { background: var(--surface); border: 1px solid var(--line); border-radius: 16px; padding: 26px 28px; margin: 14px 0 18px; position: relative; overflow: hidden; }
.d-head::before { content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 4px; background: var(--grad); }
.top { display: flex; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
h1 { font-size: 21px; flex: 1; min-width: 220px; color: var(--ink); }
.abbr { font-size: 13px; color: var(--brand-deep); background: var(--brand-soft); border-radius: 6px; padding: 2px 8px; vertical-align: 3px; }
.sub { margin-top: 10px; display: flex; align-items: center; gap: 10px; color: var(--ink-2); font-size: 13px; flex-wrap: wrap; }
.sub span { display: inline-flex; align-items: center; gap: 4px; }
.editions { margin-top: 14px; padding-top: 12px; border-top: 1px dashed #e8ecf3; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.editions .lab { font-size: 12.5px; color: #9ca3af; }
.ed { cursor: pointer; }
.content { color: var(--ink-2); white-space: pre-wrap; margin-top: 8px; font-size: 13.5px; line-height: 1.8; }
.old-v { color: var(--danger); }
.new-v { color: var(--ok); }
.c-box { margin-bottom: 16px; }
.hint { color: #9ca3af; font-size: 12px; }
.audit-tip { margin-top: 12px; border-radius: 10px; }
.verdict { margin-top: 8px; padding-top: 8px; border-top: 1px dashed #d5dae6; font-weight: 600; }
.verdict.approved { color: var(--ok); }
.verdict.pending { color: var(--warn); }
.verdict.blocked { color: var(--danger); }
.comment { display: flex; gap: 12px; padding: 14px 0; border-bottom: 1px solid var(--line-2); }
.av { width: 34px; height: 34px; border-radius: 50%; flex: none; background: var(--grad); color: #fff; display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 13px; }
.hd { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: #9ca3af; }
.hd b { color: var(--ink); font-size: 13.5px; }
.ct { margin-top: 4px; }
.cor-comp { color: var(--ink-2); font-size: 12.5px; margin-bottom: 14px; }
/* ═══════════ 手机端适配 ═══════════ */
@media (max-width: 768px) {
  .d-head { padding: 18px 14px 16px; border-radius: 14px; }
  .d-head h1 { font-size: 18px; }
  .sub { gap: 8px; font-size: 12px; }
  .sub .el-button { margin-left: 0 !important; width: 100%; }
  .comment { gap: 10px; }
  .audit-tip { margin-top: 10px; }
}
</style>
