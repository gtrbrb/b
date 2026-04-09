<template>
  <div>
    <AdminHome v-if="user.role === 'ADMIN'" />
    <StaffHome v-else-if="user.role === 'STAFF'" />
  </div>
</template>

<script>
import AdminHome from './AdminHome.vue'
import StaffHome from './StaffHome.vue'

export default {
  name: 'ManagerHomeWrapper',
  components: {
    AdminHome,
    StaffHome
  },
  data() {
    return {
      user: JSON.parse(localStorage.getItem('xm-user') || '{}')
    }
  }
}
</script>