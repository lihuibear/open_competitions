<template>
  <div class="submit-wrap">
    <h1>提交新竞赛</h1>
    <p class="sub">
      提交前系统会与库内竞赛<b>查重比对</b>（链接 / 名称相似度 / 缩写），确认非重复后进入人工审核。
      若是已有竞赛的<b>新一届</b>，管理员审核时会挂到对应系列下。
    </p>

    <el-alert v-if="auth.isAdmin" type="warning" :closable="false" style="margin-bottom:16px"
      title="管理员模式：保存后直接发布，不进入审核队列" />

    <el-card shadow="never">
      <el-form label-position="top">
        <el-row :gutter="14">
          <el-col :xs="24" :md="16">
            <el-form-item label="竞赛全称 *" required>
              <el-input v-model="form.name" placeholder="如：全国青少年信息学奥林匹克联赛" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="常用缩写">
              <el-input v-model="form.abbr" placeholder="如：NOIP" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :xs="24" :md="12">
            <el-form-item label="主办方 *" required>
              <el-input v-model="form.organizer" placeholder="如：中国计算机学会" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="官网链接 *" required>
              <el-input v-model="form.url" placeholder="https://…（用于查重与溯源）" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="面向学段 *">
          <el-select v-model="form.stages" multiple placeholder="可多选" style="width:100%">
            <el-option v-for="s in stageOptions" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="学科类别 *">
          <el-select v-model="form.subjects" multiple placeholder="可多选" style="width:100%">
            <el-option v-for="s in subjectOptions" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-row :gutter="14">
          <el-col :xs="24" :md="8">
            <el-form-item label="竞赛级别 *">
              <el-select v-model="form.level" style="width:100%">
                <el-option v-for="s in ['国际','国家级','省级','市级','校级']" :key="s" :label="s" :value="s" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="参赛费用（元）">
              <el-input-number v-model="form.fee" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="届次年份（新一届时填）">
              <el-input-number v-model="form.edition" :min="2000" :max="2100" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :xs="12" :md="6"><el-form-item label="报名开始"><el-input v-model="form.enrollStart" placeholder="2027-01-01" /></el-form-item></el-col>
          <el-col :xs="12" :md="6"><el-form-item label="报名截止"><el-input v-model="form.enrollEnd" placeholder="2027-03-01" /></el-form-item></el-col>
          <el-col :xs="12" :md="6"><el-form-item label="比赛开始"><el-input v-model="form.compStart" placeholder="2027-04-01" /></el-form-item></el-col>
          <el-col :xs="12" :md="6"><el-form-item label="比赛结束"><el-input v-model="form.compEnd" placeholder="2027-04-02" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="参赛对象">
          <el-input v-model="form.target" placeholder="如：高中在校生，以学校为单位报名" />
        </el-form-item>
        <el-form-item label="赛制 / 简介 *" required>
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="初赛形式、复赛安排、奖项设置等" />
        </el-form-item>

        <!-- 查重结果 -->
        <div v-if="dupResult" class="dup-box">
          <template v-if="dupResult.length">
            <b style="color:var(--el-color-warning)">发现 {{ dupResult.length }} 条可能重复的竞赛，请确认：</b>
            <div v-for="d in dupResult" :key="d.id" class="dup-item">
              <div class="nm">
                <b>{{ d.name }}</b> <el-tag size="small" type="info" effect="plain">{{ d.abbr }}</el-tag>
                <div class="why">命中原因：{{ d.why.join('、') }}</div>
              </div>
              <el-button size="small" @click="$router.push(`/competitions/${d.id}`)">查看</el-button>
            </div>
            <p class="hint">若以上即同一场比赛，请勿重复提交——可到该竞赛详情页「建议修改」补充信息。</p>
          </template>
          <template v-else>
            <b style="color:var(--el-color-success)">未发现相似竞赛</b>
            <p class="hint">链接比对 + 名称相似度 + 缩写匹配均无命中，可以提交。</p>
          </template>
        </div>

        <div class="actions">
          <el-button :loading="checking" @click="runDup">查重检测</el-button>
          <el-button type="primary" :loading="submitting" @click="finalSubmit">
            {{ auth.isAdmin ? '直接发布' : '提交审核' }}
          </el-button>
        </div>
      </el-form>
    </el-card>

    <el-card v-if="mySubmissions.length" shadow="never" style="margin-top:18px">
      <template #header><b>我的提交</b></template>
      <el-table :data="mySubmissions" size="small">
        <el-table-column label="竞赛">
          <template #default="{ row }">{{ row.payload.abbr || row.payload.name }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="{ PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }[row.status]">
              {{ { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="驳回理由" />
        <el-table-column prop="createdAt" label="提交时间" width="160">
          <template #default="{ row }">{{ String(row.createdAt).slice(0, 10) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { client } from '../api/client';
import { useAuthStore } from '../stores/auth';

const auth = useAuthStore();
const stageOptions = ref<string[]>([]);
const subjectOptions = ref<string[]>([]);
const dupResult = ref<any[] | null>(null);
const checking = ref(false);
const submitting = ref(false);
const mySubmissions = ref<any[]>([]);

const form = reactive({
  name: '', abbr: '', organizer: '', url: '', stages: [] as string[], subjects: [] as string[],
  level: '国家级', fee: 0, edition: undefined as number | undefined,
  enrollStart: '', enrollEnd: '', compStart: '', compEnd: '', target: '', content: '',
});

async function runDup() {
  if (!form.name) return ElMessage.warning('请先填写竞赛全称');
  checking.value = true;
  try {
    const { data } = await client.post('/submissions/check-dup', { name: form.name, abbr: form.abbr, url: form.url });
    dupResult.value = data;
  } finally {
    checking.value = false;
  }
}

async function finalSubmit() {
  if (!form.name || !form.organizer || !form.url || !form.content) return ElMessage.warning('请填写带 * 的必填项');
  if (!form.stages.length || !form.subjects.length) return ElMessage.warning('请选择面向学段与学科类别');
  submitting.value = true;
  try {
    if (auth.isAdmin) {
      await client.post('/competitions', { ...form, edition: form.edition ?? undefined });
      ElMessage.success('竞赛已发布');
    } else {
      const { data } = await client.post('/submissions', { ...form, edition: form.edition ?? undefined });
      ElMessage.success(`已提交审核${data.dupResult?.length ? '（注意：系统仍检测到相似竞赛，管理员会复核）' : ''}`);
      loadMine();
    }
    Object.assign(form, { name: '', abbr: '', organizer: '', url: '', stages: [], subjects: [], target: '', content: '', enrollStart: '', enrollEnd: '', compStart: '', compEnd: '', edition: undefined });
    dupResult.value = null;
  } finally {
    submitting.value = false;
  }
}

async function loadMine() {
  if (auth.isAdmin) return;
  const { data } = await client.get('/submissions/mine');
  mySubmissions.value = data;
}

onMounted(async () => {
  const { data: cats } = await client.get('/categories');
  stageOptions.value = cats.filter((c: any) => c.type === 'STAGE').map((c: any) => c.name);
  subjectOptions.value = cats.filter((c: any) => c.type === 'SUBJECT').map((c: any) => c.name);
  loadMine();
});
</script>

<style scoped>
.submit-wrap { max-width: 860px; margin: 0 auto; }
h1 { font-size: 22px; margin-bottom: 6px; }
.sub { color: var(--ink-2); font-size: 13px; margin-bottom: 18px; }
.dup-box { border: 1px solid var(--brand-border); background: var(--soft-neutral); border-radius: 12px; padding: 14px 16px; margin: 6px 0 14px; }
.dup-item { display: flex; align-items: center; gap: 10px; padding: 10px 12px; background: var(--surface); border: 1px solid var(--line); border-radius: 10px; margin-top: 10px; }
.dup-item .nm { flex: 1; }
.why { font-size: 12px; color: var(--warn); margin-top: 2px; }
.hint { font-size: 12px; color: var(--ink-3); margin-top: 8px; }
.actions { display: flex; gap: 10px; }
/* ═══════════ 手机端适配 ═══════════ */
@media (max-width: 768px) {
  .submit-wrap { padding: 0 2px; }
  .submit-wrap :deep(.el-card) { border-radius: 12px; }
  .submit-wrap :deep(.el-form-item__label) { font-size: 13px; }
}
</style>
