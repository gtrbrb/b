<template>
  <div>
    <div class="search">
      <el-input placeholder="请输入资产名称查询" style="width: 200px" v-model="assetsName"></el-input>
	
	 <el-button type="info" plain style="margin-left: 10px" @click="load(1)">查询</el-button>
      <el-button type="warning" plain style="margin-left: 10px" @click="reset">重置</el-button>
    </div>

    <div class="operation">
      <el-button type="primary" plain @click="handleAdd">新增</el-button>
      <el-button type="danger" plain @click="delBatch" v-if="user.role === 'ADMIN'">批量删除</el-button>
    </div>

    <div class="table">
      <el-table :data="tableData" strip @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" v-if="user.role === 'ADMIN'"></el-table-column>
        <el-table-column prop="id" label="ID" width="70" align="center" sortable></el-table-column>
        <el-table-column prop="assetsName" label="资产名称"></el-table-column>
        <el-table-column prop="assetsNo" label="资产编号"></el-table-column>
        <el-table-column prop="staffName" label="操作人"></el-table-column>
        <el-table-column prop="num" label="入库数量"></el-table-column>
        <el-table-column prop="date" label="入库日期"></el-table-column>
        <el-table-column prop="comment" label="备注"></el-table-column>
        <el-table-column prop="status" label="审核状态">
          <template v-slot="scope">
            <el-tag type="info" v-if="scope.row.status === '待审核'">待审核</el-tag>
            <el-tag type="success" v-if="scope.row.status === '通过'">通过</el-tag>
            <el-tag type="danger" v-if="scope.row.status === '拒绝'">拒绝</el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="资产标识" align="center" width="100">
          <template v-slot="scope">
            <el-button size="mini" type="info" plain @click="showQRCode(scope.row)">二维码</el-button>
          </template>
        </el-table-column>

        <el-table-column label="审核" align="center" width="180" v-if="user.role === 'ADMIN'">
          <template v-slot="scope">
            <el-button v-if="scope.row.status === '待审核'" size="mini" type="success" plain @click="changeStatus(scope.row, '通过')">通过</el-button>
            <el-button v-if="scope.row.status === '待审核'" size="mini" type="danger" plain @click="changeStatus(scope.row, '拒绝')">拒绝</el-button>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="180" v-if="user.role === 'STAFF'">
          <template v-slot="scope">
            <el-button size="mini" type="primary" plain @click="handleEdit(scope.row)" v-if="scope.row.status === '待审核'">编辑</el-button>
            <el-button size="mini" type="danger" plain @click="del(scope.row.id)" v-if="scope.row.status !== '通过'">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
            background
            @current-change="handleCurrentChange"
            :current-page="pageNum"
            :page-sizes="[5, 10, 20]"
            :page-size="pageSize"
            layout="total, prev, pager, next"
            :total="total">
        </el-pagination>
      </div>
    </div>

    <el-dialog title="资产入库" :visible.sync="fromVisible" width="40%" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="form" label-width="100px" style="padding-right: 50px" :rules="rules" ref="formRef">
        <el-form-item label="资产" prop="assetsId">
          <el-select style="width: 100%" v-model="form.assetsId">
            <el-option v-for="item in assetsList" :key="item.id" :value="item.id" :label="item.name"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="入库数量" prop="num">
          <el-input-number :min="1" v-model="form.num" placeholder="入库数量"></el-input-number>
        </el-form-item>
        <el-form-item label="备注" prop="comment">
          <el-input type="textarea" :rows="5" v-model="form.comment" placeholder="备注"></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="fromVisible = false">取 消</el-button>
        <el-button type="primary" @click="save">确 定</el-button>
      </div>
    </el-dialog>

    <el-dialog title="资产专属二维码" :visible.sync="qrVisible" width="300px" center destroy-on-close>
      <div id="qrcode" style="display: flex; justify-content: center; margin-bottom: 15px;"></div>
      <div style="text-align: center; font-size: 16px; font-weight: bold;">
        资产编号: {{ currentAssetsNo }}
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="qrVisible = false">关 闭</el-button>
        <el-button type="primary" @click="printQRCode">打 印</el-button>
      </div>
    </el-dialog>

  </div>
</template>

<script>
// 引入二维码插件
import QRCode from 'qrcodejs2'

export default {
  name: "AssetsIn", // 修复了原代码中写错的 assetsName: "AssetsIn"
  data() {
    return {
      tableData: [],  // 所有的数据
      pageNum: 1,   // 当前的页码
      pageSize: 10,  // 每页显示的个数
      total: 0,
      assetsName: null,
      fromVisible: false,
      form: {},
      user: JSON.parse(localStorage.getItem('xm-user') || '{}'),
      rules: {
      },
      ids: [],
      assetsList: [],
      
      // 新增：二维码相关的变量
      qrVisible: false,      // 控制二维码弹窗显示
      currentAssetsNo: '',   // 当前正在查看的资产编号
      qrObj: null            // 二维码实例对象
    }
  },
  created() {
    this.load(1)

    this.$request.get('/assets/selectAll').then(res => {
      this.assetsList = res.data || []
    })
  },
  methods: {
    changeStatus(row, status) {
      this.form = JSON.parse(JSON.stringify(row))
      this.form.status = status
      this.$confirm('您确定'+status+'吗？', '确认审核', {type: "warning"}).then(response => {
        this.$request.put('/assetsIn/update', this.form).then(res => {
          if (res.code === '200') {
            this.$message.success('审核成功')
            this.load(1)
          } else {
            this.$message.error(res.msg)  // 弹出错误的信息
          }
        })
      }).catch(e => {})
    },
    handleAdd() {   // 新增数据
      this.form = {}  // 新增数据的时候清空数据
      this.fromVisible = true   // 打开弹窗
    },
    handleEdit(row) {   // 编辑数据
      this.form = JSON.parse(JSON.stringify(row))  // 给form对象赋值  注意要深拷贝数据
      this.fromVisible = true   // 打开弹窗
    },
    save() {   // 保存按钮触发的逻辑  它会触发新增或者更新
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          this.$request({
            url: this.form.id ? '/assetsIn/update' : '/assetsIn/add',
            method: this.form.id ? 'PUT' : 'POST',
            data: this.form
          }).then(res => {
            if (res.code === '200') {  // 表示成功保存
              this.$message.success('保存成功')
              this.load(1)
              this.fromVisible = false
            } else {
              this.$message.error(res.msg)  // 弹出错误的信息
            }
          })
        }
      })
    },
    del(id) {   // 单个删除
      this.$confirm('您确定删除吗？', '确认删除', {type: "warning"}).then(response => {
        this.$request.delete('/assetsIn/delete/' + id).then(res => {
          if (res.code === '200') {   // 表示操作成功
            this.$message.success('操作成功')
            this.load(1)
          } else {
            this.$message.error(res.msg)  // 弹出错误的信息
          }
        })
      }).catch(() => {
      })
    },
    handleSelectionChange(rows) {   // 当前选中的所有的行数据
      this.ids = rows.map(v => v.id)
    },
    delBatch() {   // 批量删除
      if (!this.ids.length) {
        this.$message.warning('请选择数据')
        return
      }
      this.$confirm('您确定批量删除这些数据吗？', '确认删除', {type: "warning"}).then(response => {
        this.$request.delete('/assetsIn/delete/batch', {data: this.ids}).then(res => {
          if (res.code === '200') {   // 表示操作成功
            this.$message.success('操作成功')
            this.load(1)
          } else {
            this.$message.error(res.msg)  // 弹出错误的信息
          }
        })
      }).catch(() => {
      })
    },
    load(pageNum) {  // 分页查询
      if (pageNum) this.pageNum = pageNum
      this.$request.get('/assetsIn/selectPage', {
        params: {
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          assetsName: this.assetsName,
        }
      }).then(res => {
        if (res.code === '200') {
          this.tableData = res.data?.list
          this.total = res.data?.total
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    reset() {
      this.assetsName = null
      this.load(1)
    },
    handleCurrentChange(pageNum) {
      this.load(pageNum)
    },

    // 展示二维码的方法（拼接完整信息）
    showQRCode(row) {
      if (!row.assetsNo) {
        this.$message.warning('该资产暂无资产编号，无法生成二维码！')
        return
      }
      this.currentAssetsNo = row.assetsNo
      this.qrVisible = true
      
      // 使用 $nextTick 确保弹窗 DOM 渲染完毕后再生成二维码
      this.$nextTick(() => {
        // 清除上一次生成的二维码
        document.getElementById('qrcode').innerHTML = ''
        
        // 拼接你想展示的所有资产信息（\n 代表换行）
        const textContent = 
          `资产编号: ${row.assetsNo}\n` +
          `资产名称: ${row.assetsName || '未知'}\n` +
          `入库数量: ${row.num || 0}\n` +
          `入库日期: ${row.date || '未知'}\n` +
          `操作人员: ${row.staffName || '未知'}\n` +
          `审核状态: ${row.status || '未知'}`;

        // 生成二维码
        this.qrObj = new QRCode('qrcode', {
          text: textContent,           // 传入拼接好的完整字符串
          width: 180,
          height: 180,
          colorDark: '#000000',
          colorLight: '#ffffff',
          // 因为内容变多了，容错率建议改成 M (中等)，防止二维码太密集导致普通手机扫不出
          correctLevel: QRCode.CorrectLevel.M 
        })
      })
    },

    // 新增：打印二维码的方法
    printQRCode() {
      const printContent = document.getElementById('qrcode').innerHTML
      const windowUrl = 'about:blank'
      const uniqueName = new Date()
      const windowName = 'Print' + uniqueName.getTime()
      const printWindow = window.open(windowUrl, windowName, 'left=50000,top=50000,width=0,height=0')
      printWindow.document.write(`
        <html>
          <head>
            <title>打印资产标签</title>
            <style>
              body { text-align: center; margin-top: 50px; font-family: "Microsoft YaHei", sans-serif; }
              img { margin: 0 auto; }
            </style>
          </head>
          <body>
            ${printContent}
            <h2>资产编号: ${this.currentAssetsNo}</h2>
          </body>
        </html>
      `)
      printWindow.document.close()
      printWindow.focus()
      
      // 延迟触发打印以确保图片加载
      setTimeout(() => {
        printWindow.print()
        printWindow.close()
      }, 200)
    }
  }
}
</script>

<style scoped>
</style>