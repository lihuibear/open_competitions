<template>
  <div class="console">
    <!-- ═══════════ 侧边栏 ═══════════ -->
    <aside class="side">
      <div class="brand" @click="$router.push('/admin')">
        <span class="mark"><el-icon :size="18"><Trophy /></el-icon></span>
        <span class="brand-txt"><b>赛集控制台</b><i>审核 · 内容 · 运营</i></span>
      </div>

      <nav class="nav">
        <div class="menu-group">审核中心</div>
        <button v-for="m in MENU_REVIEW" :key="m.key" class="menu" :class="{ on: tab === m.key }" @click="tab = m.key">
          <el-icon :size="16"><component :is="m.icon" /></el-icon>
          <span class="txt">{{ m.label }}</span>
          <span v-if="m.badge && stats[m.badge]" class="badge">{{ stats[m.badge] }}</span>
        </button>

        <div class="menu-group">内容管理</div>
        <button v-for="m in MENU_CONTENT" :key="m.key" class="menu" :class="{ on: tab === m.key }" @click="tab = m.key">
          <el-icon :size="16"><component :is="m.icon" /></el-icon>
          <span class="txt">{{ m.label }}</span>
        </button>

        <div class="menu-group">系统</div>
        <button class="menu" :class="{ on: tab === 'users' }" @click="tab = 'users'">
          <el-icon :size="16"><User /></el-icon><span class="txt">用户管理</span>
        </button>
        <button class="menu" :class="{ on: tab === 'ann' }" @click="tab = 'ann'">
          <el-icon :size="16"><Bell /></el-icon><span class="txt">公告管理</span>
          <span v-if="announcements.length" class="badge">{{ announcements.length }}</span>
        </button>
        <button class="menu" :class="{ on: tab === 'smtp' }" @click="tab = 'smtp'">
          <el-icon :size="16"><Message /></el-icon><span class="txt">邮件设置</span>
          <span class="badge dot" :class="{ ok: smtpConfigured }" />
        </button>
        <button class="menu" :class="{ on: tab === 'logs' }" @click="tab = 'logs'">
          <el-icon :size="16"><Document /></el-icon><span class="txt">操作日志</span>
        </button>
      </nav>

      <div class="side-foot">
        <button class="menu foot-link" @click="$router.push('/')">
          <el-icon :size="16"><ArrowLeft /></el-icon><span class="txt">返回前台首页</span>
        </button>
        <div class="user-chip">
          <span class="av">{{ auth.user?.nickname?.[0] }}</span>
          <span class="u-txt"><b>{{ auth.user?.nickname }}</b><i>{{ auth.user?.email }}</i></span>
        </div>
      </div>
    </aside>

    <!-- ═══════════ 主区域 ═══════════ -->
    <main class="main">
      <header class="c-head">
        <div>
          <h1>{{ currentTitle }}</h1>
          <p class="c-sub">{{ currentSub }}</p>
        </div>
        <el-dropdown @command="onTheme">
          <el-button circle :title="'主题：' + themeName"><el-icon><Brush /></el-icon></el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-for="t in THEMES" :key="t.id" :command="t.id">
                {{ t.name }}<span class="theme-desc">{{ t.desc }}</span>
                <el-icon v-if="t.id === theme"><Check /></el-icon>
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <!-- ────── 总览 ────── -->
      <section v-show="tab === 'dash'">
        <div class="stats">
          <div v-for="s in statCards" :key="s.key" class="stat" :class="{ wbon: s.warn && stats[s.key] > 0 }">
            <span class="s-ico"><el-icon :size="18"><component :is="s.icon" /></el-icon></span>
            <span class="s-txt">
              <span class="v">{{ stats[s.key] ?? '–' }}</span>
              <span class="l">{{ s.label }}</span>
            </span>
          </div>
        </div>

        <div class="panel" style="margin-bottom:14px">
          <div class="panel-h"><b>访问与注册趋势</b><span>近 30 天（访问量按竞赛详情浏览计）</span></div>
          <div ref="trendEl" class="trend-chart" />
        </div>

        <div class="dash-grid">
          <div class="panel">
            <div class="panel-h"><b>待办事项</b><span>三路审核队列实时汇总</span></div>
            <div class="todo-row" @click="tab = 'subs'">
              <span class="t-ico"><el-icon :size="16"><UploadFilled /></el-icon></span>
              <span class="t-txt"><b>新竞赛提交</b><i>查重比对后人工确认，可挂载为系列新一届</i></span>
              <span class="cnt" :class="{ hot: stats.pendingSubs > 0 }">{{ stats.pendingSubs ?? 0 }}</span>
              <el-icon class="arr"><ArrowRight /></el-icon>
            </div>
            <div class="todo-row" @click="tab = 'cors'">
              <span class="t-ico"><el-icon :size="16"><EditPen /></el-icon></span>
              <span class="t-txt"><b>纠错建议</b><i>diff 对比，采纳后自动更新并留版本历史</i></span>
              <span class="cnt" :class="{ hot: stats.pendingCors > 0 }">{{ stats.pendingCors ?? 0 }}</span>
              <el-icon class="arr"><ArrowRight /></el-icon>
            </div>
            <div class="todo-row" @click="tab = 'cmts'">
              <span class="t-ico"><el-icon :size="16"><ChatLineRound /></el-icon></span>
              <span class="t-txt"><b>评论复核</b><i>机审转人工与举报达阈值自动隐藏的评论</i></span>
              <span class="cnt" :class="{ hot: stats.pendingComments > 0 }">{{ stats.pendingComments ?? 0 }}</span>
              <el-icon class="arr"><ArrowRight /></el-icon>
            </div>
            <div v-if="!(stats.pendingSubs || stats.pendingCors || stats.pendingComments)" class="all-clear">
              三路审核队列均无积压，全部处理完毕
            </div>
          </div>

          <div class="panel">
            <div class="panel-h"><b>快捷入口</b><span>常用管理功能</span></div>
            <div class="quick-grid">
              <button class="qtile" @click="tab = 'comps'"><el-icon :size="15"><List /></el-icon>竞赛管理</button>
              <button class="qtile" @click="tab = 'words'"><el-icon :size="15"><Key /></el-icon>敏感词库</button>
              <button class="qtile" @click="tab = 'cats'"><el-icon :size="15"><Files /></el-icon>分类管理</button>
              <button class="qtile" @click="tab = 'users'"><el-icon :size="15"><User /></el-icon>用户管理</button>
              <button class="qtile" @click="tab = 'logs'"><el-icon :size="15"><Document /></el-icon>操作日志</button>
              <button class="qtile" @click="$router.push('/submit')"><el-icon :size="15"><UploadFilled /></el-icon>新增竞赛</button>
            </div>
          </div>
        </div>
      </section>

      <!-- ────── 提交审核 ────── -->
      <section v-show="tab === 'subs'">
        <div v-for="s in submissions" :key="s.id" class="qcard">
          <div class="hd">
            <b>{{ s.payload.name }}</b>
            <el-tag v-if="s.payload.abbr" size="small" effect="plain">{{ s.payload.abbr }}</el-tag>
            <el-tag size="small" type="info" effect="plain">提交人：{{ s.submitter.nickname }}</el-tag>
          </div>
          <div class="kv">
            <span>主办方：<b>{{ s.payload.organizer }}</b></span>
            <span>级别：<b>{{ s.payload.level }}</b></span>
            <span>学段：<b>{{ s.payload.stages?.join('/') }}</b></span>
            <span>学科：<b>{{ s.payload.subjects?.join('/') }}</b></span>
            <span>报名：<b>{{ s.payload.enrollStart || '?' }} ~ {{ s.payload.enrollEnd || '?' }}</b></span>
          </div>
          <p class="content">{{ s.payload.content }}</p>
          <el-alert v-if="s.dupResult?.length" type="warning" :closable="false"
            :title="`系统查重提示：与 ${s.dupResult.map((d) => d.name).join('、')} 相似，请人工确认是否重复`" />
          <div v-else class="ok-tip">系统查重：未发现重复</div>
          <div class="ops">
            <div class="series">
              <el-select v-model="s._parentId" placeholder="作为已有系列的新一届（可选）" clearable size="small" style="width:280px">
                <el-option v-for="o in seriesOptions" :key="o.id" :label="o.abbr || o.name" :value="o.id" />
              </el-select>
              <el-input-number v-if="s._parentId" v-model="s._edition" :min="2000" :max="2100" size="small" style="width:120px;margin-left:8px" />
            </div>
            <div>
              <el-button type="success" size="small" @click="reviewSub(s, 'approve')">通过并发布</el-button>
              <el-button type="danger" size="small" plain @click="reviewSub(s, 'reject')">驳回</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!submissions.length" description="没有待审核的新竞赛提交" :image-size="80" />
      </section>

      <!-- ────── 纠错审核 ────── -->
      <section v-show="tab === 'cors'">
        <div v-for="c in corrections" :key="c.id" class="qcard">
          <div class="hd">
            <b>{{ c.competition.abbr || c.competition.name }}</b>
            <el-tag size="small" type="info" effect="plain">建议人：{{ c.submitter.nickname }}</el-tag>
          </div>
          <div class="diff">
            <div class="cell old"><div class="lb">当前值（{{ FIELD_LABELS[c.field] || c.field }}）</div>{{ c.oldValue || '（空）' }}</div>
            <div class="cell new"><div class="lb">建议改为</div>{{ c.newValue }}</div>
          </div>
          <p class="content">依据：{{ c.evidence }}</p>
          <div class="ops">
            <span />
            <div>
              <el-button type="success" size="small" @click="reviewCor(c, 'adopt')">采纳并更新</el-button>
              <el-button type="danger" size="small" plain @click="reviewCor(c, 'reject')">驳回</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!corrections.length" description="没有待审核的纠错建议" :image-size="80" />
      </section>

      <!-- ────── 评论复核 ────── -->
      <section v-show="tab === 'cmts'">
        <div v-for="c in comments" :key="c.id" class="qcard">
          <div class="hd">
            <b>{{ c.competition.abbr || c.competition.name }}</b>
            <el-tag size="small" :type="c.status === 'FLAGGED' ? 'danger' : 'warning'">
              {{ c.status === 'FLAGGED' ? `举报 ${c.reports} 条 · 已自动隐藏` : '待人工复核' }}
            </el-tag>
            <el-tag size="small" type="info" effect="plain">{{ c.user.nickname }}</el-tag>
          </div>
          <p class="content quote">{{ c.content }}</p>
          <div v-if="c.blockedReason" class="ok-tip warn">{{ c.blockedReason }}</div>
          <div class="ops">
            <span />
            <div>
              <el-button type="success" size="small" @click="reviewCmt(c, 'approve')">通过展示</el-button>
              <el-button type="danger" size="small" plain @click="reviewCmt(c, 'block')">屏蔽</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!comments.length" description="没有待复核的评论" :image-size="80" />
      </section>

      <!-- ────── 竞赛管理 ────── -->
      <section v-show="tab === 'comps'">
        <div class="toolbar">
          <el-input v-model="compQuery" placeholder="搜索名称 / 缩写 / 主办方" clearable style="width:260px" @keyup.enter="compPage = 1; loadComps()" @clear="compPage = 1; loadComps()">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button @click="compPage = 1; loadComps()">搜索</el-button>
          <el-button type="primary" @click="$router.push('/submit')">新增竞赛</el-button>
          <el-button :loading="linkChecking" @click="runLinkCheck"><el-icon v-if="!linkChecking"><LinkIcon /></el-icon>&nbsp;官网巡检</el-button>
          <el-button @click="importVisible = true"><el-icon><Download /></el-icon>&nbsp;批量导入</el-button>
        </div>
        <div class="panel">
          <el-table :data="comps" size="small" :row-class-name="({ row }) => row.offline ? 'row-off' : ''">
            <el-table-column label="竞赛" min-width="220">
              <template #default="{ row }">
                <b>{{ row.name }}</b>
                <el-tag v-if="row.edition" size="small" effect="plain" style="margin-left:4px">{{ row.edition }} 届</el-tag>
                <el-tag v-if="row.parentId" size="small" type="info" effect="plain" style="margin-left:4px">历届</el-tag>
                <div class="sub-text">{{ row.organizer }}</div>
              </template>
            </el-table-column>
            <el-table-column label="学段/学科" min-width="130">
              <template #default="{ row }">{{ row.stages.join('/') }}<br /><span class="sub-text">{{ row.subjects.join('/') }}</span></template>
            </el-table-column>
            <el-table-column label="标签" min-width="120">
              <template #default="{ row }">
                <template v-if="row.tags?.length">
                  <el-tag v-for="t in row.tags" :key="t" size="small" type="primary" effect="plain" round style="margin:1px 3px 1px 0">{{ t }}</el-tag>
                </template>
                <span v-else class="sub-text">—</span>
              </template>
            </el-table-column>
            <el-table-column prop="level" label="级别" width="70" />
            <el-table-column label="报名截止" width="105">
              <template #default="{ row }">{{ row.enrollEnd || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="76">
              <template #default="{ row }">
                <el-tag size="small" :type="row.offline ? 'danger' : 'success'">{{ row.offline ? '已下架' : '在架' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="62">
              <template #default="{ row }">{{ row.source === 'USER' ? '社区' : '官方' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
                <el-button link :type="row.offline ? 'success' : 'danger'" size="small" @click="toggleOffline(row)">
                  {{ row.offline ? '上架' : '下架' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination background layout="total, prev, pager, next" :total="compTotal" :page-size="20" :current-page="compPage" @current-change="(p: number) => { compPage = p; loadComps(); }" />
          </div>
        </div>
      </section>

      <!-- ────── 敏感词库 ────── -->
      <section v-show="tab === 'words'">
        <div class="toolbar">
          <el-input v-model="wordForm.word" placeholder="新增敏感词" style="width:160px" />
          <el-select v-model="wordForm.category" style="width:120px">
            <el-option v-for="c in ['辱骂', '广告引流', '诈骗', '色情', '涉政', '其他']" :key="c" :label="c" :value="c" />
          </el-select>
          <el-select v-model="wordForm.level" style="width:110px">
            <el-option label="直接屏蔽" value="BLOCK" />
            <el-option label="打码发布" value="REPLACE" />
            <el-option label="转人工" value="REVIEW" />
          </el-select>
          <el-button type="primary" @click="addWord">添加</el-button>
          <span class="hint-line">级别：屏蔽=拦截不入库 · 打码=***后发布 · 转人工=进复核队列</span>
        </div>

        <div class="panel testbox">
          <div class="panel-h"><b>实时测试</b><span>与评论区同一套引擎，不计频率</span></div>
          <div class="testbox-bd">
            <el-input v-model="testText" type="textarea" :rows="2" placeholder="输入变体试试：傻 傻 逼 ／ 加ＶＸ１２３ ／ 他他妈妈的 ／ www.baidu.com" />
            <div v-if="testResult" class="audit">
              <div v-for="(a, i) in testResult.audit" :key="i" class="ln">
                <span :class="a.ok ? 'ok' : 'hit'">{{ a.ok ? '✓' : '✗' }}</span>
                <span><b>{{ a.layer }}</b>　<span class="note">{{ a.note }}</span></span>
              </div>
              <div class="verdict" :class="testResult.decision">{{ verdictOf(testResult.decision) }}</div>
            </div>
          </div>
        </div>

        <div class="panel">
          <el-table :data="words" size="small">
            <el-table-column prop="word" label="词" width="140"><template #default="{ row }"><b>{{ row.word }}</b></template></el-table-column>
            <el-table-column prop="category" label="分类" width="100" />
            <el-table-column label="级别" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="{ BLOCK: 'danger', REPLACE: 'warning', REVIEW: 'primary' }[row.level]" effect="light">
                  {{ { BLOCK: '屏蔽', REPLACE: '打码', REVIEW: '转人工' }[row.level] }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="启用" width="80">
              <template #default="{ row }">
                <el-switch :model-value="row.enabled" @change="(v) => toggleWord(row, v)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-popconfirm title="确认删除该敏感词？" @confirm="deleteWord(row)">
                  <template #reference><el-button link type="danger" size="small">删除</el-button></template>
                </el-popconfirm>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <!-- ────── 分类管理 ────── -->
      <section v-show="tab === 'cats'">
        <div v-for="group in [
          { type: 'STAGE', title: '学段分类' },
          { type: 'SUBJECT', title: '学科分类' },
          { type: 'TAG', title: '标签' },
        ]" :key="group.type" class="panel cat-group">
          <div class="panel-h cat-head">
            <b>{{ group.title }}</b>
            <div class="cat-add">
              <el-input v-model="catForm[group.type]" placeholder="新分类名称" size="small" style="width:140px" @keyup.enter="addCategory(group.type)" />
              <el-button size="small" type="primary" @click="addCategory(group.type)">添加</el-button>
            </div>
          </div>
          <div class="cat-list">
            <div v-for="c in categories.filter((x) => x.type === group.type)" :key="c.id" class="cat-item">
              <el-input v-model="c.name" size="small" style="width:120px" @change="updateCategory(c, { name: c.name })" />
              <span class="cat-lab">排序</span>
              <el-input-number v-model="c.sort" size="small" :min="0" :max="999" controls-position="right" style="width:90px" @change="updateCategory(c, { sort: c.sort })" />
              <el-switch v-model="c.visible" size="small" active-text="显示" inactive-text="隐藏" @change="updateCategory(c, { visible: c.visible })" />
              <el-popconfirm :title="`确认删除分类「${c.name}」？`" @confirm="deleteCategory(c)">
                <template #reference><el-button link type="danger" size="small">删除</el-button></template>
              </el-popconfirm>
            </div>
          </div>
        </div>
      </section>

      <!-- ────── 用户管理 ────── -->
      <section v-show="tab === 'users'">
        <div class="toolbar">
          <el-input v-model="userQuery" placeholder="搜索昵称 / 邮箱 / 手机号" clearable style="width:260px" @keyup.enter="userPage = 1; loadUsers()" @clear="userPage = 1; loadUsers()">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button @click="userPage = 1; loadUsers()">搜索</el-button>
        </div>
        <div class="panel">
          <el-table :data="users" size="small">
            <el-table-column prop="nickname" label="昵称" width="140"><template #default="{ row }"><b>{{ row.nickname }}</b></template></el-table-column>
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="email" label="邮箱" min-width="170" />
            <el-table-column label="角色" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.role === 'ADMIN' ? 'danger' : 'info'">{{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="creditScore" label="信誉分" width="76" />
            <el-table-column label="状态" width="76">
              <template #default="{ row }">
                <el-tag size="small" :type="{ NORMAL: 'success', MUTED: 'warning', BANNED: 'danger' }[row.status]">
                  {{ { NORMAL: '正常', MUTED: '禁言', BANNED: '封禁' }[row.status] }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <template v-if="row.role !== 'ADMIN'">
                  <el-button v-if="row.status === 'NORMAL'" link type="warning" size="small" @click="setUserStatus(row, 'MUTED')">禁言</el-button>
                  <el-button v-else-if="row.status === 'MUTED'" link type="danger" size="small" @click="setUserStatus(row, 'BANNED')">封禁</el-button>
                  <el-button v-else link type="success" size="small" @click="setUserStatus(row, 'NORMAL')">解封</el-button>
                </template>
                <span v-else class="sub-text">—</span>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination background layout="total, prev, pager, next" :total="userTotal" :page-size="20" :current-page="userPage" @current-change="(p: number) => { userPage = p; loadUsers(); }" />
          </div>
        </div>
      </section>

      <!-- ────── 公告管理 ────── -->
      <section v-show="tab === 'ann'">
        <div class="panel" style="margin-bottom:14px">
          <div class="panel-h"><b>发布公告</b><span>全体用户将收到站内通知，前台顶部显示横幅</span></div>
          <div class="smtp-bd">
            <el-form label-width="70px" style="max-width:760px">
              <el-form-item label="标题"><el-input v-model="annForm.title" maxlength="60" show-word-limit placeholder="公告标题" /></el-form-item>
              <el-form-item label="内容">
                <el-input v-model="annForm.body" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="公告正文（将同时作为站内通知与前台横幅内容）" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="annPosting" @click="publishAnn">发布并通知全员</el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>
        <div class="panel">
          <el-table :data="announcements" size="small">
            <el-table-column prop="title" label="标题" min-width="200">
              <template #default="{ row }"><b>{{ row.title }}</b></template>
            </el-table-column>
            <el-table-column prop="body" label="内容" min-width="300">
              <template #default="{ row }"><span class="sub-text">{{ row.body.slice(0, 80) }}{{ row.body.length > 80 ? '…' : '' }}</span></template>
            </el-table-column>
            <el-table-column prop="author" label="发布人" width="100" />
            <el-table-column prop="createdAt" label="发布时间" width="150" />
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-popconfirm title="确认删除该公告？（对应站内通知一并删除）" @confirm="removeAnn(row)">
                  <template #reference><el-button link type="danger" size="small">删除</el-button></template>
                </el-popconfirm>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!announcements.length" description="还没有发布过公告" :image-size="80" />
        </div>
      </section>

      <!-- ────── 邮件设置 ────── -->
      <section v-show="tab === 'smtp'">
        <div class="panel">
          <div class="panel-h">
            <b>邮件设置（SMTP）</b>
            <span>注册验证码发信邮箱，保存后立即生效 {{ smtpConfigured ? '· 已配置' : '· 未配置（开发模式注册直接返回验证码）' }}</span>
          </div>
          <div class="smtp-bd">
            <el-form label-width="110px" style="max-width:620px">
              <el-form-item label="SMTP 服务器"><el-input v-model="smtpForm.host" placeholder="如 smtp.qq.com" /></el-form-item>
              <el-form-item label="端口">
                <el-input-number v-model="smtpForm.port" :min="1" :max="65535" />
                <span class="hint-line" style="margin-left:10px">465（SSL）/ 587（STARTTLS）</span>
              </el-form-item>
              <el-form-item label="发信账号"><el-input v-model="smtpForm.user" placeholder="如 3254705573@qq.com" /></el-form-item>
              <el-form-item label="授权码 / 密码">
                <el-input v-model="smtpForm.pass" type="password" show-password
                  :placeholder="smtpConfigured ? '已保存（留空保持不变）' : 'SMTP 授权码（非邮箱登录密码）'" />
              </el-form-item>
              <el-form-item label="发件人显示">
                <el-input v-model="smtpForm.from" placeholder='如 赛集 <3254705573@qq.com>，留空同发信账号' />
              </el-form-item>
              <el-form-item label=" " label-width="110px">
                <el-button type="primary" :loading="smtpSaving" @click="saveSmtp">保存配置</el-button>
                <el-button :disabled="!smtpConfigured" :loading="smtpTesting" @click="sendTestMail">发送测试邮件</el-button>
                <el-input v-model="testTo" placeholder="测试收件邮箱" style="width:200px;margin-left:8px" />
              </el-form-item>
            </el-form>
          </div>
        </div>
      </section>

      <!-- ────── 操作日志 ────── -->
      <section v-show="tab === 'logs'">
        <div class="panel">
          <el-table :data="logs" size="small">
            <el-table-column prop="createdAt" label="时间" width="150" />
            <el-table-column prop="admin" label="操作人" width="100" />
            <el-table-column label="动作" width="130">
              <template #default="{ row }"><b>{{ row.action }}</b></template>
            </el-table-column>
            <el-table-column label="对象" width="130">
              <template #default="{ row }">{{ TARGET_LABELS[row.targetType] || row.targetType }} #{{ row.targetId }}</template>
            </el-table-column>
            <el-table-column label="变更内容" min-width="240">
              <template #default="{ row }">
                <code v-if="row.after" class="log-detail">{{ summarize(row.after) }}</code>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!logs.length" description="暂无操作记录" :image-size="80" />
          <div class="pager">
            <el-pagination background layout="total, prev, pager, next" :total="logTotal" :page-size="20" :current-page="logPage" @current-change="(p: number) => { logPage = p; loadLogs(); }" />
          </div>
        </div>
      </section>
    </main>

    <!-- 批量导入竞赛 -->
    <el-dialog v-model="importVisible" title="批量导入 / 更新竞赛" width="640px">
      <el-alert type="info" :closable="false" style="margin-bottom:12px"
        title="粘贴 JSON 数组，按名称匹配：已存在则更新给定字段，不存在则新建。单次最多 500 条。"
        description='字段：name（必填）、url（必填）、organizer、level、enrollStart/ enrollEnd / compStart / compEnd（YYYY-MM-DD）、fee、target、content、awards、abbr、edition。此接口也是未来爬虫/外部数据源的统一入库通道。' />
      <el-input v-model="importText" type="textarea" :rows="12" spellcheck="false"
        placeholder='[
  { "name": "示例竞赛", "url": "https://example.com", "organizer": "主办方", "enrollEnd": "2027-01-31" }
]' />
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importPosting" @click="submitImport">导入</el-button>
      </template>
    </el-dialog>

    <!-- 编辑竞赛弹窗 -->
    <el-dialog v-model="editVisible" :title="`编辑：${String(editForm.name ?? '').slice(0, 24)}`" width="640px">
      <el-form label-width="92px">
        <el-form-item label="竞赛全称"><el-input v-model="editForm.name" /></el-form-item>
        <el-form-item label="标签">
          <el-select v-model="editForm.tags" multiple filterable allow-create default-first-option
            placeholder="选择或输入新标签（回车创建），如：大学竞赛白名单" style="width:100%">
            <el-option v-for="t in tagOptions" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="缩写"><el-input v-model="editForm.abbr" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="主办方"><el-input v-model="editForm.organizer" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="16"><el-form-item label="官网链接"><el-input v-model="editForm.url" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="级别">
            <el-select v-model="editForm.level" style="width:100%">
              <el-option v-for="l in ['国际', '国家级', '省级', '市级', '校级']" :key="l" :label="l" :value="l" />
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="报名开始"><el-input v-model="editForm.enrollStart" placeholder="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="报名截止"><el-input v-model="editForm.enrollEnd" placeholder="YYYY-MM-DD" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="比赛开始"><el-input v-model="editForm.compStart" placeholder="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="比赛结束"><el-input v-model="editForm.compEnd" placeholder="YYYY-MM-DD" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="费用(元)"><el-input-number v-model="editForm.fee" :min="0" style="width:100%" /></el-form-item></el-col>
          <el-col :span="16"><el-form-item label="参赛对象"><el-input v-model="editForm.target" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="赛制说明"><el-input v-model="editForm.content" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="奖项设置"><el-input v-model="editForm.awards" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editPosting" @click="saveEdit">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  ArrowLeft, ArrowRight, Search, Trophy, Brush, Check, Document, User, Warning, Message, Bell,
  Odometer, UploadFilled, EditPen, ChatLineRound, List, Key, Files, Link as LinkIcon, Download, View as ViewIcon,
} from '@element-plus/icons-vue';
import * as echarts from 'echarts/core';
import { LineChart } from 'echarts/charts';
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';
import { client } from '../api/client';
import { useAuthStore } from '../stores/auth';
import { THEMES, applyTheme, currentTheme } from '../theme';

echarts.use([LineChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer]);

const FIELD_LABELS: Record<string, string> = {
  name: '竞赛名称', organizer: '主办方', url: '官网链接', signupUrl: '报名链接',
  enrollStart: '报名开始时间', enrollEnd: '报名截止时间', compStart: '比赛开始时间', compEnd: '比赛结束时间',
  fee: '参赛费用(元)', target: '参赛对象',
};
const TARGET_LABELS: Record<string, string> = {
  competition: '竞赛', submission: '提交', correction: '纠错', comment: '评论',
  sensitiveWord: '敏感词', category: '分类', user: '用户',
};

const MENU_REVIEW = [
  { key: 'dash', label: '总览', icon: Odometer, badge: null as string | null, title: '总览', sub: '平台运行数据与待办事项' },
  { key: 'subs', label: '新竞赛提交', icon: UploadFilled, badge: 'pendingSubs', title: '新竞赛提交', sub: '查重比对 + 人工确认，可挂载为系列新一届' },
  { key: 'cors', label: '纠错建议', icon: EditPen, badge: 'pendingCors', title: '纠错建议', sub: 'diff 对比采纳后自动更新并留版本历史' },
  { key: 'cmts', label: '评论复核', icon: ChatLineRound, badge: 'pendingComments', title: '评论复核', sub: '机审转人工与举报达阈值自动隐藏的评论' },
];
const MENU_CONTENT = [
  { key: 'comps', label: '竞赛管理', icon: List, title: '竞赛管理', sub: '搜索、编辑、上下架（含历届联动）' },
  { key: 'words', label: '敏感词库', icon: Key, title: '敏感词库', sub: 'DFA 词库热更新，附实时测试' },
  { key: 'cats', label: '分类管理', icon: Files, title: '分类管理', sub: '学段 / 学科的增删、排序与显隐' },
];
const SECTION_META: Record<string, { title: string; sub: string }> = {
  ...Object.fromEntries([...MENU_REVIEW, ...MENU_CONTENT].map((m) => [m.key, { title: m.title, sub: m.sub }])),
  users: { title: '用户管理', sub: '禁言 / 封禁 / 解封，信誉分查看' },
  ann: { title: '公告管理', sub: '发布全员公告：站内通知 + 前台顶部横幅' },
  smtp: { title: '邮件设置', sub: '注册验证码发信邮箱（SMTP），保存后立即生效' },
  logs: { title: '操作日志', sub: '所有后台写操作留痕（含变更内容）' },
};

const auth = useAuthStore();
const tab = ref('dash');
const theme = ref(currentTheme());
const themeName = computed(() => THEMES.find((t) => t.id === theme.value)?.name || '');
const currentTitle = computed(() => SECTION_META[tab.value]?.title || '');
const currentSub = computed(() => SECTION_META[tab.value]?.sub || '');

function onTheme(id: string) {
  applyTheme(id);
  theme.value = id;
}

const stats = reactive<any>({});
const submissions = ref<any[]>([]);
const corrections = ref<any[]>([]);
const comments = ref<any[]>([]);
const seriesOptions = ref<any[]>([]);

const compQuery = ref('');
const comps = ref<any[]>([]);
const compTotal = ref(0);
const compPage = ref(1);
const words = ref<any[]>([]);
const categories = ref<any[]>([]);
const users = ref<any[]>([]);
const userTotal = ref(0);
const userPage = ref(1);
const logs = ref<any[]>([]);
const logTotal = ref(0);
const logPage = ref(1);
const announcements = ref<any[]>([]);
const linkChecking = ref(false);
const importVisible = ref(false);
const importPosting = ref(false);
const importText = ref('');

const wordForm = reactive({ word: '', category: '辱骂', level: 'REVIEW' });
const catForm = reactive<Record<string, string>>({ STAGE: '', SUBJECT: '', TAG: '' });
const tagOptions = computed(() => categories.value.filter((c: any) => c.type === 'TAG').map((c: any) => c.name));
const userQuery = ref('');
const testText = ref('');
const testResult = ref<any>(null);

const editVisible = ref(false);
const editPosting = ref(false);
const editForm = reactive<any>({});
const editId = ref(0);

const statCards = [
  { key: 'comps', label: '在架竞赛', icon: Trophy },
  { key: 'pendingSubs', label: '待审 · 新竞赛', icon: UploadFilled, warn: true },
  { key: 'pendingCors', label: '待审 · 纠错', icon: EditPen, warn: true },
  { key: 'pendingComments', label: '待审 · 评论/举报', icon: ChatLineRound, warn: true },
  { key: 'users', label: '注册用户', icon: User },
  { key: 'registers30d', label: '新注册（30天）', icon: User },
  { key: 'visits30d', label: '访问量（30天）', icon: Odometer },
  { key: 'totalViews', label: '累计详情浏览', icon: ViewIcon },
  { key: 'enabledWords', label: '敏感词（启用）', icon: Key },
  { key: 'restricted', label: '受限用户', icon: Warning },
];

function verdictOf(d: string) {
  return {
    pass: '✓ 判定：直接发布',
    replace: `判定：打码后发布 → 「${testResult.value?.masked}」`,
    review: '判定：转人工复核',
    block: '✗ 判定：直接拦截',
  }[d] || '';
}

function summarize(after: any) {
  return Object.entries(after || {})
    .filter(([, v]) => v !== null && v !== undefined)
    .map(([k, v]) => `${k}=${String(v).slice(0, 40)}`)
    .join('  ');
}

async function loadCore() {
  const [s, subs, cors, cmts, series] = await Promise.all([
    client.get('/admin/stats'),
    client.get('/admin/review/submissions'),
    client.get('/admin/review/corrections'),
    client.get('/admin/review/comments'),
    client.get('/admin/series-options'),
  ]);
  Object.assign(stats, s.data);
  submissions.value = subs.data;
  corrections.value = cors.data;
  comments.value = cmts.data;
  seriesOptions.value = series.data;
}

async function loadComps() {
  const { data } = await client.get('/admin/competitions', {
    params: { q: compQuery.value || undefined, page: compPage.value, pageSize: 20 },
  });
  comps.value = data.items;
  compTotal.value = data.total;
}

async function loadWords() {
  const { data } = await client.get('/admin/words');
  words.value = data;
}

async function loadCategories() {
  const { data } = await client.get('/admin/categories');
  categories.value = data;
}

async function loadUsers() {
  const { data } = await client.get('/admin/users', {
    params: { q: userQuery.value || undefined, page: userPage.value, pageSize: 20 },
  });
  users.value = data.items;
  userTotal.value = data.total;
}

async function loadLogs() {
  const { data } = await client.get('/admin/logs', { params: { page: logPage.value, pageSize: 20 } });
  logs.value = data.items;
  logTotal.value = data.total;
}

async function reviewSub(s: any, action: 'approve' | 'reject') {
  let reason: string | undefined;
  if (action === 'reject') {
    try {
      const { value } = await ElMessageBox.prompt('驳回理由（将通知提交者）', '驳回', { inputPlaceholder: '必填' });
      reason = value;
    } catch { return; }
    if (!reason) return ElMessage.warning('驳回理由必填');
  }
  await client.put(`/admin/review/submissions/${s.id}`, {
    action, reason,
    parentId: action === 'approve' ? s._parentId : undefined,
    edition: action === 'approve' && s._parentId ? s._edition : undefined,
  });
  ElMessage.success(action === 'approve' ? '已通过并发布' : '已驳回并通知提交者');
  loadCore(); loadLogs();
}

async function reviewCor(c: any, action: 'adopt' | 'reject') {
  let reason: string | undefined;
  if (action === 'reject') {
    try {
      const { value } = await ElMessageBox.prompt('驳回理由（将通知提交者）', '驳回', { inputPlaceholder: '必填' });
      reason = value;
    } catch { return; }
    if (!reason) return ElMessage.warning('驳回理由必填');
  }
  await client.put(`/admin/review/corrections/${c.id}`, { action, reason });
  ElMessage.success(action === 'adopt' ? '已采纳，信息已更新并记录版本历史' : '已驳回并通知提交者');
  loadCore(); loadLogs();
}

async function reviewCmt(c: any, action: 'approve' | 'block') {
  await client.put(`/admin/review/comments/${c.id}`, { action });
  ElMessage.success(action === 'approve' ? '已通过，前台展示' : '已屏蔽');
  loadCore(); loadLogs();
}

// ── 敏感词 ──
let testTimer: ReturnType<typeof setTimeout>;
watch(testText, (v) => {
  if (testTimer) clearTimeout(testTimer);
  if (!v.trim()) { testResult.value = null; return; }
  testTimer = setTimeout(async () => {
    const { data } = await client.post('/admin/words/test', { text: v });
    testResult.value = data;
  }, 400);
});

async function addWord() {
  if (!wordForm.word.trim()) return ElMessage.warning('请输入敏感词');
  await client.post('/admin/words', wordForm);
  ElMessage.success('已添加，词库即时生效');
  wordForm.word = '';
  loadWords(); loadCore(); loadLogs();
}

async function toggleWord(row: any, enabled: boolean) {
  await client.put(`/admin/words/${row.id}/toggle`, { enabled });
  row.enabled = enabled;
  ElMessage.success(enabled ? '已启用' : '已停用');
  loadCore(); loadLogs();
}

async function deleteWord(row: any) {
  await client.delete(`/admin/words/${row.id}`);
  ElMessage.success('已删除');
  loadWords(); loadCore(); loadLogs();
}

// ── 分类 ──
async function addCategory(type: 'STAGE' | 'SUBJECT' | 'TAG') {
  const name = catForm[type]?.trim();
  if (!name) return ElMessage.warning('请输入分类名称');
  await client.post('/admin/categories', { type, name });
  ElMessage.success('已添加');
  catForm[type] = '';
  loadCategories();
}

async function updateCategory(c: any, patch: any) {
  try {
    await client.put(`/admin/categories/${c.id}`, patch);
    ElMessage.success('已保存');
    loadLogs();
  } catch {
    loadCategories();
  }
}

async function deleteCategory(c: any) {
  try {
    await client.delete(`/admin/categories/${c.id}`);
    ElMessage.success('已删除');
    loadCategories(); loadLogs();
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '删除失败');
  }
}

// ── 竞赛管理 ──
function openEdit(row: any) {
  editId.value = row.id;
  Object.assign(editForm, {
    name: row.name, abbr: row.abbr ?? '', organizer: row.organizer, url: row.url, level: row.level,
    enrollStart: row.enrollStart ?? '', enrollEnd: row.enrollEnd ?? '',
    compStart: row.compStart ?? '', compEnd: row.compEnd ?? '',
    fee: row.fee, target: row.target ?? '', content: row.content, awards: row.awards ?? '',
    tags: row.tags ? [...row.tags] : [],
  });
  editVisible.value = true;
}

async function saveEdit() {
  editPosting.value = true;
  try {
    await client.put(`/admin/competitions/${editId.value}/edit`, editForm);
    ElMessage.success('已保存');
    editVisible.value = false;
    loadComps(); loadLogs();
  } finally {
    editPosting.value = false;
  }
}

async function toggleOffline(row: any) {
  await client.put(`/admin/competitions/${row.id}/offline`, { offline: !row.offline });
  ElMessage.success(row.offline ? '已上架（含历届）' : '已下架（含历届）');
  loadComps(); loadCore(); loadLogs();
}

// ── 用户 ──
const STATUS_TEXT: Record<string, string> = { MUTED: '禁言', BANNED: '封禁', NORMAL: '解封恢复正常' };
async function setUserStatus(row: any, status: 'NORMAL' | 'MUTED' | 'BANNED') {
  await client.put(`/admin/users/${row.id}/status`, { status });
  ElMessage.success(`已将「${row.nickname}」${STATUS_TEXT[status]}`);
  loadUsers(); loadCore(); loadLogs();
}

// ── 邮件设置 ──
const smtpForm = reactive<any>({ host: 'smtp.qq.com', port: 465, user: '', pass: '', from: '' });
const smtpConfigured = ref(false);
const smtpSaving = ref(false);
const smtpTesting = ref(false);
const testTo = ref('');

async function loadSmtp() {
  const { data } = await client.get('/admin/settings/smtp');
  smtpConfigured.value = !!data.configured;
  if (data.configured) {
    smtpForm.host = data.host;
    smtpForm.port = data.port;
    smtpForm.user = data.user;
    smtpForm.from = data.from || '';
  }
}

async function saveSmtp() {
  if (!smtpForm.host || !smtpForm.user) return ElMessage.warning('请填写 SMTP 服务器和发信账号');
  smtpSaving.value = true;
  try {
    const { data } = await client.put('/admin/settings/smtp', {
      host: smtpForm.host, port: smtpForm.port, user: smtpForm.user,
      ...(smtpForm.pass ? { pass: smtpForm.pass } : {}),
      ...(smtpForm.from !== '' ? { from: smtpForm.from } : {}),
    });
    smtpConfigured.value = !!data.configured;
    smtpForm.pass = '';
    ElMessage.success('SMTP 配置已保存，即已生效');
  } finally {
    smtpSaving.value = false;
  }
}

async function sendTestMail() {
  if (!testTo.value) return ElMessage.warning('请填写测试收件邮箱');
  smtpTesting.value = true;
  try {
    const { data } = await client.post('/admin/settings/smtp/test', { to: testTo.value });
    ElMessage.success(data.message || '测试邮件已发送');
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '发送失败，请检查配置');
  } finally {
    smtpTesting.value = false;
  }
}

// ── 看板趋势图 ──
const trendEl = ref<HTMLElement>();
let chart: echarts.ECharts | null = null;

function cssVar(name: string, fallback: string) {
  const v = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  return v || fallback;
}

function renderTrend() {
  if (!trendEl.value || !stats.daily?.length) return;
  if (!chart) chart = echarts.init(trendEl.value);
  const muted = cssVar('--ink-3', '#94a3b8');
  const line = cssVar('--line', '#e6eaf2');
  const brand = cssVar('--brand', '#2563eb');
  const warn = cssVar('--warn', '#b45309');
  chart.setOption({
    grid: { left: 40, right: 16, top: 36, bottom: 28 },
    tooltip: { trigger: 'axis' },
    legend: { data: ['访问量', '注册量'], right: 12, top: 2, itemWidth: 14, textStyle: { color: muted, fontSize: 12 } },
    xAxis: {
      type: 'category',
      data: stats.daily.map((d: any) => d.date),
      axisLabel: { color: muted, fontSize: 11 },
      axisLine: { lineStyle: { color: line } },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: muted, fontSize: 11 },
      splitLine: { lineStyle: { color: line } },
    },
    series: [
      { name: '访问量', type: 'line', smooth: true, symbol: 'circle', symbolSize: 5, data: stats.daily.map((d: any) => d.visits), itemStyle: { color: brand }, lineStyle: { width: 2 }, areaStyle: { color: brand + '14' } },
      { name: '注册量', type: 'line', smooth: true, symbol: 'circle', symbolSize: 5, data: stats.daily.map((d: any) => d.registers), itemStyle: { color: warn }, lineStyle: { width: 2 } },
    ],
  });
}

watch(() => stats.daily, () => nextTick(renderTrend));
watch(theme, () => nextTick(renderTrend));
onMounted(() => {
  nextTick(renderTrend);
  window.addEventListener('resize', onResize);
});
onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize);
  chart?.dispose();
});
function onResize() {
  chart?.resize();
}

// ── 公告 ──
const annForm = reactive({ title: '', body: '' });
const annPosting = ref(false);

async function loadAnnouncements() {
  const { data } = await client.get('/announcements/list');
  announcements.value = data;
}

async function publishAnn() {
  if (!annForm.title.trim() || !annForm.body.trim()) return ElMessage.warning('标题和内容都不能为空');
  try {
    await ElMessageBox.confirm('公告将通知全部用户（站内通知 + 前台横幅），确认发布？', '发布公告', { type: 'warning' });
  } catch { return; }
  annPosting.value = true;
  try {
    const { data } = await client.post('/announcements', { title: annForm.title, body: annForm.body });
    ElMessage.success(`已发布，站内通知 ${data.notified} 位用户`);
    annForm.title = annForm.body = '';
    loadAnnouncements();
  } finally {
    annPosting.value = false;
  }
}

async function removeAnn(row: any) {
  await client.delete(`/announcements/${row.id}`);
  ElMessage.success('已删除（含对应站内通知）');
  loadAnnouncements();
}

// ── 官网巡检 + 批量导入 ──
async function runLinkCheck() {
  linkChecking.value = true;
  try {
    const { data } = await client.post('/admin/competitions/link-check');
    if (!data.dead.length) {
      ElMessage.success(`巡检完成：${data.checked} 个官网全部可达`);
    } else {
      const lines = data.dead.slice(0, 12).map((d: any) => `${d.name}（${d.status}）`).join('<br/>');
      ElMessageBox.alert(
        `<p>共检查 ${data.checked} 个官网，${data.dead.length} 个异常：</p><p style="color:var(--danger);font-size:13px">${lines}${data.dead.length > 12 ? '<br/>…' : ''}</p>`,
        '官网巡检结果',
        { dangerouslyUseHTMLString: true, confirmButtonText: '知道了' },
      ).catch(() => {});
    }
  } finally {
    linkChecking.value = false;
  }
}

async function submitImport() {
  let items: any[];
  try {
    items = JSON.parse(importText.value);
  } catch {
    return ElMessage.error('JSON 解析失败，请检查格式（应为数组）');
  }
  importPosting.value = true;
  try {
    const { data } = await client.post('/admin/competitions/import', { items });
    ElMessage.success(`导入完成：新建 ${data.created}，更新 ${data.updated}，跳过 ${data.skipped.length}`);
    importVisible.value = false;
    importText.value = '';
    loadComps(); loadCore();
  } finally {
    importPosting.value = false;
  }
}

loadCore();
loadComps();
loadWords();
loadCategories();
loadUsers();
loadLogs();
loadSmtp();
loadAnnouncements();
</script>

<style scoped>
/* ═══════════ 布局骨架：浮层式双栏 ═══════════ */
.console { display: flex; gap: 14px; min-height: 100vh; padding: 14px; background: var(--page); }
.main {
  flex: 1; min-width: 0; padding: 10px 12px 48px;
  background: radial-gradient(760px 300px at 85% -80px, var(--brand-soft-2), transparent 68%);
}

/* ═══════════ 侧边栏 ═══════════ */
.side {
  width: 236px; flex: none; display: flex; flex-direction: column;
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.05);
  position: sticky; top: 14px; height: calc(100vh - 28px); overflow-y: auto;
}
.brand { display: flex; align-items: center; gap: 11px; padding: 16px 16px 14px; cursor: pointer; }
.mark {
  width: 36px; height: 36px; border-radius: 11px; background: var(--grad); color: #fff;
  display: flex; align-items: center; justify-content: center; flex: none;
  box-shadow: 0 4px 12px var(--brand-soft-2);
}
.brand-txt { display: flex; flex-direction: column; line-height: 1.25; }
.brand-txt b { font-size: 15px; font-weight: 700; color: var(--ink); }
.brand-txt i { font-style: normal; font-size: 11px; color: var(--ink-3); }

.menu-group { font-size: 11px; letter-spacing: .09em; padding: 14px 22px 5px; color: var(--ink-3); }
.menu {
  display: flex; align-items: center; gap: 10px; width: calc(100% - 20px);
  margin: 1px 10px; padding: 8px 10px; border: none; border-radius: 9px;
  background: transparent; cursor: pointer; font: inherit; text-align: left;
  color: var(--ink-2); font-size: 13.5px; transition: background-color .15s, color .15s;
}
.menu .el-icon { color: var(--ink-3); transition: color .15s; }
.menu:hover { background: var(--soft-neutral); color: var(--ink); }
.menu:hover .el-icon { color: var(--ink-2); }
.menu.on { background: var(--brand-soft); color: var(--brand-deep); font-weight: 600; }
.menu.on .el-icon { color: var(--brand); }
.badge {
  margin-left: auto; background: var(--danger); color: #fff; font-size: 10.5px;
  border-radius: 9px; padding: 1px 7px; min-width: 18px; text-align: center; font-weight: 600;
}
.side-foot { margin-top: auto; padding: 10px; border-top: 1px solid var(--line-2); }
.foot-link { color: var(--ink-3); }
.user-chip { display: flex; align-items: center; gap: 10px; margin-top: 4px; padding: 9px 10px; border-radius: 12px; background: var(--soft-neutral); }
.av {
  width: 34px; height: 34px; border-radius: 50%; background: var(--grad); color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; flex: none;
}
.u-txt { display: flex; flex-direction: column; min-width: 0; line-height: 1.3; }
.u-txt b { font-size: 13px; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.u-txt i { font-style: normal; font-size: 11px; color: var(--ink-3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

/* ═══════════ 头部 ═══════════ */
.c-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 14px; margin-bottom: 18px; flex-wrap: wrap; padding: 8px 2px 0; }
.c-head h1 { font-size: 21px; font-weight: 700; letter-spacing: .01em; }
.c-sub { color: var(--ink-3); font-size: 13px; margin-top: 2px; }
.theme-desc { color: var(--ink-3); font-size: 12px; margin-left: 6px; }

/* ═══════════ 面板通用 ═══════════ */
.panel { background: var(--surface); border: 1px solid var(--line); border-radius: 14px; overflow: hidden; }
.panel-h { display: flex; align-items: baseline; gap: 10px; padding: 14px 16px 10px; }
.panel-h b { font-size: 14px; font-weight: 600; }
.panel-h span { font-size: 12px; color: var(--ink-3); }

/* ═══════════ 总览：统计卡 ═══════════ */
.stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin-bottom: 14px; }
.stat {
  display: flex; align-items: center; gap: 12px; padding: 14px 16px;
  background: var(--surface); border: 1px solid var(--line); border-radius: 14px;
  transition: transform .15s, box-shadow .15s, border-color .15s;
}
.stat:hover { transform: translateY(-2px); border-color: var(--brand-border); box-shadow: 0 8px 22px rgba(15, 23, 42, 0.07); }
.s-ico {
  width: 40px; height: 40px; border-radius: 11px; background: var(--brand-soft); color: var(--brand);
  display: flex; align-items: center; justify-content: center; flex: none;
}
.s-txt { display: flex; flex-direction: column; min-width: 0; line-height: 1.2; }
.stat .v { font-size: 22px; font-weight: 700; font-variant-numeric: tabular-nums; }
.stat .l { font-size: 12px; color: var(--ink-3); margin-top: 3px; }
.stat.wbon .s-ico { background: var(--warn-soft); color: var(--warn); }
.stat.wbon .v { color: var(--warn); }

/* ═══════════ 总览：待办 + 快捷入口 ═══════════ */
.dash-grid { display: grid; grid-template-columns: 1.25fr 1fr; gap: 14px; }
.todo-row {
  display: flex; align-items: center; gap: 12px; padding: 12px 16px;
  border-top: 1px solid var(--line-2); cursor: pointer; transition: background-color .15s;
}
.todo-row:hover { background: var(--brand-soft); }
.t-ico {
  width: 34px; height: 34px; border-radius: 10px; background: var(--soft-neutral); color: var(--ink-2);
  display: flex; align-items: center; justify-content: center; flex: none;
}
.todo-row:hover .t-ico { background: var(--brand-soft); color: var(--brand); }
.t-txt { display: flex; flex-direction: column; min-width: 0; flex: 1; line-height: 1.35; }
.t-txt b { font-size: 13.5px; font-weight: 600; }
.t-txt i { font-style: normal; font-size: 12px; color: var(--ink-3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cnt {
  font-size: 13px; font-weight: 700; font-variant-numeric: tabular-nums; color: var(--ink-3);
  background: var(--soft-neutral); border-radius: 9px; padding: 2px 10px;
}
.cnt.hot { color: #fff; background: var(--danger); }
.arr { color: var(--ink-3); flex: none; }
.all-clear { border-top: 1px solid var(--line-2); padding: 14px 16px; font-size: 13px; color: var(--ok); }
.quick-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; padding: 2px 14px 14px; }
.qtile {
  display: flex; align-items: center; justify-content: center; gap: 7px; padding: 13px 8px;
  border: 1px solid var(--line); border-radius: 10px; background: transparent; cursor: pointer;
  font: inherit; font-size: 13px; color: var(--ink-2);
  transition: border-color .15s, background-color .15s, color .15s;
}
.qtile .el-icon { color: var(--ink-3); transition: color .15s; }
.qtile:hover { border-color: var(--brand-border); background: var(--brand-soft); color: var(--brand-deep); }
.qtile:hover .el-icon { color: var(--brand); }

/* ═══════════ 表格区 ═══════════ */
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 12px; flex-wrap: wrap; }
.hint-line { font-size: 12px; color: var(--ink-3); }
.sub-text { font-size: 12px; color: var(--ink-3); }
:deep(.row-off) td { opacity: 0.55; }
.panel :deep(.el-table) { --el-table-header-bg-color: transparent; --el-table-row-hover-bg-color: var(--brand-soft); }
.panel :deep(.el-table th.el-table__cell) { background: transparent; color: var(--ink-3); font-weight: 600; font-size: 12px; }
.panel :deep(.el-table .el-table__cell) { padding: 9px 0; }
.console :deep(.el-button) { border-radius: 8px; }

/* ═══════════ 审核卡片 ═══════════ */
.qcard {
  background: var(--surface); border: 1px solid var(--line); border-radius: 14px;
  padding: 14px 16px; margin-bottom: 12px; transition: border-color .15s, box-shadow .15s;
}
.qcard:hover { border-color: var(--brand-border); box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06); }
.hd { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; flex-wrap: wrap; }
.kv { display: flex; gap: 10px; flex-wrap: wrap; font-size: 13px; color: var(--ink-2); margin-bottom: 6px; }
.kv b { color: var(--ink); font-weight: 500; }
.content { font-size: 13px; color: var(--ink-2); margin: 6px 0; }
.quote { background: var(--soft-neutral); border-radius: 8px; padding: 9px 12px; }
.ok-tip { font-size: 12px; color: var(--ok); margin-top: 6px; }
.ok-tip.warn { color: var(--warn); }
.diff { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin: 10px 0; font-size: 13px; }
.diff .cell { border-radius: 10px; padding: 8px 12px; }
.diff .old { background: var(--danger-soft); border: 1px solid var(--line); }
.diff .new { background: var(--ok-soft); border: 1px solid var(--line); }
.diff .lb { font-size: 11px; color: var(--ink-2); margin-bottom: 3px; }
.ops { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; gap: 10px; flex-wrap: wrap; }
.series { display: flex; align-items: center; }

/* ═══════════ 敏感词测试 ═══════════ */
.testbox { margin-bottom: 14px; }
.testbox-bd { padding: 0 16px 14px; }
.audit { background: var(--soft-neutral); border: 1px solid var(--line); border-radius: 10px; padding: 12px 14px; margin-top: 10px; font-size: 12.5px; }
.audit .ln { display: flex; gap: 8px; padding: 3px 0; }
.audit .ok { color: var(--ok); }
.audit .hit { color: var(--danger); }
.audit .note { color: var(--ink-2); }
.verdict { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--line); font-weight: 600; }
.verdict.pass { color: var(--ok); }
.verdict.replace { color: var(--warn); }
.verdict.review { color: var(--warn); }
.verdict.block { color: var(--danger); }

/* ═══════════ 分类管理 ═══════════ */
.cat-group { margin-bottom: 14px; }
.cat-head { justify-content: space-between; align-items: center; }
.cat-add { display: flex; gap: 8px; }
.cat-list { display: flex; flex-wrap: wrap; gap: 10px; padding: 0 14px 14px; }
.cat-item { display: flex; align-items: center; gap: 8px; background: var(--soft-neutral); border: 1px solid var(--line); border-radius: 10px; padding: 8px 10px; }
.cat-lab { font-size: 12px; color: var(--ink-3); }
.log-detail { font-size: 11.5px; background: var(--soft-neutral); padding: 1px 6px; border-radius: 4px; }

/* ═══════════ 邮件设置 ═══════════ */
.smtp-bd { padding: 4px 16px 18px; }
.badge.dot { min-width: 8px; width: 8px; height: 8px; padding: 0; border-radius: 50%; background: var(--danger); }
.badge.dot.ok { background: var(--ok); }

/* ═══════════ 看板图表 / 分页 ═══════════ */
.trend-chart { height: 280px; padding: 0 10px 10px; }
.pager { display: flex; justify-content: flex-end; padding: 10px 14px; border-top: 1px solid var(--line-2); }

/* ═══════════ 响应式 ═══════════ */
@media (max-width: 1200px) {
  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dash-grid { grid-template-columns: 1fr; }
}
@media (max-width: 900px) {
  .console { flex-direction: column; padding: 10px; gap: 10px; }
  .side { position: static; width: 100%; height: auto; }
  .nav { display: flex; flex-wrap: wrap; gap: 2px; padding: 0 8px 8px; }
  .menu-group { display: none; }
  .menu { width: auto; }
  .side-foot { display: flex; gap: 10px; align-items: center; }
  .user-chip { margin-top: 0; flex: 1; }
}
</style>
