<template>
  <div class="dashboard-container">
    <div class="welcome-card">
      <div class="welcome-text">您好，{{ user?.name }}！欢迎来到员工专属主页</div>
      <div class="current-date">{{ currentDate }}</div>
    </div>

    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-icon" style="background-color: #e1f3d8; color: #67C23A;">
          <i class="el-icon-s-goods"></i>
        </div>
        <div class="stat-info">
          <div class="stat-title">我名下的资产</div>
          <div class="stat-value">{{ stats.assetsCount || 0 }} 件</div>
        </div>
      </div>
      
      <div class="stat-card">
        <div class="stat-icon" style="background-color: #faecd8; color: #E6A23C;">
          <i class="el-icon-s-tools"></i>
        </div>
        <div class="stat-info">
          <div class="stat-title">我的报修记录</div>
          <div class="stat-value">{{ stats.repairsCount || 0 }} 次</div>
        </div>
      </div>
    </div>

    <div class="tables-row">
      <div class="table-card">
        <div class="table-header">
          <div class="table-title">我的资产明细</div>
          <el-button size="mini" type="primary" plain @click="$router.push('/manager/staffAssets')">查看更多</el-button>
        </div>
        <div class="table-container">
          <el-table :data="myAssets" height="300" style="width: 100%">
            <el-table-column prop="no" label="资产编号" width="120" align="center"></el-table-column>
            <el-table-column prop="name" label="资产名称" min-width="120" align="center"></el-table-column>
            <el-table-column prop="model" label="规格型号" min-width="120" align="center"></el-table-column>
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template v-slot="scope">
                <el-tag size="mini" :type="getStatusTagType(scope.row.status)">
                  {{ scope.row.status }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      
      <div class="table-card">
        <div class="table-header">
          <div class="table-title">我的报修记录</div>
          <el-button size="mini" type="primary" plain @click="$router.push('/manager/assetsRepair')">查看更多</el-button>
        </div>
        <div class="table-container">
          <el-table :data="myRepairs" height="300" style="width: 100%">
            <el-table-column prop="assetsName" label="资产名称" min-width="120" align="center"></el-table-column>
            <el-table-column prop="date" label="报修日期" width="100" align="center"></el-table-column>
            <el-table-column prop="faultDesc" label="故障描述" show-overflow-tooltip min-width="150" align="center"></el-table-column>
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template v-slot="scope">
                <el-tag size="mini" :type="getResultTagType(scope.row.status)">
                  {{ scope.row.status }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <div class="bottom-card notice-list-card">
      <div class="card-title">公司公告</div>
      <el-timeline style="padding: 10px 10px 0 0; margin-top: 5px;">
        <el-timeline-item 
          v-for="item in notices" 
          :key="item.id" 
          :timestamp="item.time"
          placement="top"
        >
          <el-card shadow="hover" style="cursor:pointer" @click.native="showNotice(item)">
            <div style="font-weight:bold; font-size: 15px;">{{ item.title }}</div>
            <div style="margin-top:8px; color:#606266; font-size:13px">
              {{ item.content.length > 50 ? item.content.substring(0, 50) + '...' : item.content }}
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <div v-if="notices.length === 0" style="text-align: center; color: #999; padding: 20px;">
        暂无公告
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'StaffHome',
  data() {
    return {
      user: JSON.parse(localStorage.getItem('xm-user') || '{}'),
      currentDate: new Date().toLocaleDateString('zh-CN', { 
        year: 'numeric', month: 'long', day: 'numeric', weekday: 'long'
      }),
      stats: { assetsCount: 0, repairsCount: 0 },
      myAssets: [],
      myRepairs: [],
      notices: [] // 新增公告数据
    }
  },
  created() {
    this.loadMyAssets();
    this.loadMyRepairs();
    this.loadNotices(); // 加载公告
  },
  methods: {
    async loadMyAssets() {
      try {
        const res = await this.$request.get('/assets/selectAll');
        if (res.code === '200') {
          // 关键判断：根据角色分流显示
          if (this.user.role === 'ADMIN') {
            // 如果是管理员，直接显示数据库里所有的资产
            this.myAssets = res.data || [];
          } else {
            // 如果是普通员工，只过滤出责任人是自己的资产
            this.myAssets = (res.data || []).filter(item => 
              item.staffId === this.user.id || 
              item.staffName === this.user.name
            );
          }
          // 统一更新首页显示的数字
          this.stats.assetsCount = this.myAssets.length;
        }
      } catch (error) { 
        console.error('加载资产失败', error);
      }
    },
    
    // 获取我的报修记录（万能匹配字段模式）
    async loadMyRepairs() {
      try {
        const res = await this.$request.get('/assetsRepair/selectAll');
        if (res.code === '200') {
          this.myRepairs = (res.data || []).filter(item => 
            item.applyUserName === this.user.name || 
            item.applyUser === this.user.name || 
            item.applyUserId === this.user.id ||
            item.staffName === this.user.name ||
            item.userName === this.user.name
          );
          this.stats.repairsCount = this.myRepairs.length;
        }
      } catch (error) { console.error('加载报修失败', error) }
    },

    // 获取公告数据
    async loadNotices() {
      try {
        const res = await this.$request.get('/notice/selectAll');
        if (res.code === '200') {
          this.notices = res.data || [];
        }
      } catch (error) { console.error('加载公告失败', error) }
    },

    // 查看公告详情弹窗
    showNotice(notice) {
      this.$alert(notice.content, notice.title, {
        confirmButtonText: '确定',
        customClass: 'notice-detail'
      });
    },

    getStatusTagType(status) {
      switch(status) {
        case '在库': return 'info';
        case '在用': return 'success';
        case '维修': return 'warning';
        case '报废': return 'danger';
        default: return '';
      }
    },
    getResultTagType(result) {
      switch(result) {
        case '正常': case '已完成': return 'success';
        case '处理中': case '待审核': return 'warning';
        case '已驳回': return 'danger';
        default: return 'info';
      }
    }
  }
}
</script>

<style scoped>
.dashboard-container { padding: 10px; }
.welcome-card { background: linear-gradient(135deg, #67C23A, #a0cfff); color: white; padding: 20px; border-radius: 8px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); }
.welcome-text { font-size: 20px; font-weight: bold; }
.current-date { font-size: 16px; opacity: 0.9; }
.stats-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 15px; margin-bottom: 20px; }
.stat-card { background: white; border-radius: 8px; padding: 20px; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05); display: flex; align-items: center; border: 1px solid #ebeef5; }
.stat-icon { width: 60px; height: 60px; border-radius: 8px; display: flex; justify-content: center; align-items: center; font-size: 30px; margin-right: 15px; }
.stat-title { font-size: 14px; color: #606266; margin-bottom: 5px; }
.stat-value { font-size: 28px; font-weight: bold; color: #303133; }
.tables-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 15px; margin-bottom: 20px; }
.table-card { background: white; border-radius: 8px; padding: 15px; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05); display: flex; flex-direction: column; border: 1px solid #ebeef5; }
.table-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 15px; }
.table-title { font-size: 16px; font-weight: bold; color: #303133; border-left: 4px solid #409EFF; padding-left: 10px; }

/* 公告卡片样式 */
.bottom-card { background: white; border-radius: 8px; padding: 15px; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05); border: 1px solid #ebeef5;}
.card-title { font-size: 16px; font-weight: bold; color: #303133; border-left: 4px solid #E6A23C; padding-left: 10px; margin-bottom: 15px; }
.notice-list-card { max-height: 400px; overflow-y: auto; }
.notice-list-card::-webkit-scrollbar { width: 6px; }
.notice-list-card::-webkit-scrollbar-thumb { background: #C0C4CC; border-radius: 3px; }

@media (max-width: 1000px) { .stats-row, .tables-row { grid-template-columns: 1fr; } }
</style>

<style>
/* 修复弹窗过小的问题 */
.notice-detail { width: 60% !important; }
.notice-detail .el-message-box__content { white-space: pre-wrap; line-height: 1.6; max-height: 60vh; overflow-y: auto; }
</style>