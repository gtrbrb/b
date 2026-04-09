<template>
  <div class="container">
    <div class="top-header">企业固定资产管理系统</div>
    <div class="login-box">
      <div style="text-align: center; font-size: 26px; margin-bottom: 30px; font-weight: bold; color: #00A3A3; text-shadow: 0 2px 4px rgba(0, 163, 163, 0.1);">欢迎使用</div>
      <el-form :model="form" :rules="rules" ref="formRef">
        
        <el-form-item prop="username">
          <el-input size="medium" prefix-icon="el-icon-user" placeholder="请输入账号" v-model="form.username"></el-input>
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input size="medium" prefix-icon="el-icon-lock" placeholder="请输入密码" show-password v-model="form.password"></el-input>
        </el-form-item>
        
        <el-form-item prop="role">
          <el-select v-model='form.role' style="width: 100%;">
            <el-option value="ADMIN" label="管理员"></el-option>
            <el-option value="STAFF" label="员工"></el-option>
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <div style="display: flex; align-items: center">
            <div style="flex: 1; margin-right: 10px;">
              <el-input size="medium" v-model="code" placeholder="请输入验证码"></el-input>
            </div>
            <Identify style="border-radius: 4px; overflow: hidden; cursor: pointer; box-shadow: 0 2px 5px rgba(0,0,0,0.1);" @click.native="refreshCode" :identify-code="identifyCode"/>
          </div>
        </el-form-item>
        
        <el-form-item style="margin-top: 30px;">
          <el-button class="glow-btn" size="medium" @click="login">登 录</el-button>
        </el-form-item>
        
        <div style="display: flex; align-items: center; margin-top: -10px;">
          <div style="flex: 1"></div>
          <div style="flex: 1; text-align: right; font-size: 13px;">
            还没有账号？请 <a href="javascript:void(0)" @click="$router.push('/register')" style="color: #00A3A3; font-weight: bold; transition: all 0.2s; text-decoration: none;">注册</a>
          </div>
        </div>
        
      </el-form>
    </div>
  </div>
</template>

<script>
import Identify from "@/components/Identify";
export default {
  name: "Login",
  components: {Identify},
  data() {
    return {
      form: { role: 'STAFF' },
      code: '',
      identifyCode: '',
      identifyCodes: '3456789ABCDEFGHGKMNPQRSTUVWXY',
      rules: {
        username: [
          { required: true, message: '请输入账号', trigger: 'blur' },
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
        ]
      }
    }
  },
  created() {
    this.refreshCode()
  },
  methods: {
    login() {
      if(this.code.toLowerCase()!==this.identifyCode.toLowerCase()){
        this.$message.warning("验证码错误")
        this.refreshCode()
        this.code=''
        return
      }
      this.$refs['formRef'].validate((valid) => {
        if (valid) {
          this.$request.post('/login', this.form).then(res => {
            if (res.code === '200') {
              localStorage.setItem("xm-user", JSON.stringify(res.data))
              this.$router.push('/')
              this.$message.success('登录成功')
            } else {
              this.refreshCode()
              this.code=''
              this.$message.error(res.msg)
            }
          })
        }
      })
    },
    refreshCode() {
      this.identifyCode = ''
      this.makeCode(this.identifyCodes, 4)
    },
    makeCode(o, l) {
      for (let i = 0; i < l; i++) {
        this.identifyCode += this.identifyCodes[Math.floor(Math.random() * (this.identifyCodes.length))]
      }
    },
  }
}
</script>

<style scoped>
.container {
  height: 100vh;
  overflow: hidden;
  /* 原版背景图片 */
  background: url("@/assets/imgs/bg.jpg");
  background-size: cover;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #666;
  position: relative;
}

.top-header {
  width: 100%; 
  padding: 15px 30px; 
  font-size: 24px; 
  font-weight: bold;
  /* 顶部改为白灰色半透明 */
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.6);
  color: #00A3A3; /* 清晰的湖蓝 */
  position: absolute; 
  top: 0;
  box-shadow: 0 4px 15px rgba(0,0,0,0.03);
}

.login-box {
  width: 400px;
  padding: 40px;
  /* 登录框极致纯白，取消激进模糊 */
  background-color: rgba(255, 255, 255, 0.9);
  border-radius: 10px;
  border: 1px solid #eaeaea;
  box-shadow: 0 12px 35px rgba(0,0,0,0.05); /* 使用更沉稳的灰色阴影 */
  /* 取消呼吸浮动动画，改为平滑淡入 */
  animation: fadeIn 0.5s ease-in-out;
}

@keyframes fadeIn {
    from { opacity: 0; transform: translateY(10px); }
    to { opacity: 1; transform: translateY(0); }
}

.glow-btn {
  width: 100%; 
  border: none; 
  color: white;
  /* 蓝色系渐变登录按钮 */
  background: linear-gradient(90deg, #33B5B5 0%, #00A3A3 100%);
  box-shadow: 0 4px 12px rgba(0, 163, 163, 0.3);
  font-size: 16px;
  border-radius: 6px;
  transition: all 0.2s;
}

.glow-btn:hover {
  box-shadow: 0 6px 18px rgba(0, 163, 163, 0.6);
  transform: translateY(-1px);
}

::v-deep .el-input__inner {
  border-radius: 6px;
}
</style>