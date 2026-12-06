<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue';
import * as echarts from 'echarts';
import { getEmpJobDataApi, getEmpGenderDataApi } from '@/api/report';

//图表容器
const jobChartRef = ref(null);
const genderChartRef = ref(null);
let jobChart = null;
let genderChart = null;

//窗口大小变化时重绘
const handleResize = () => {
  jobChart && jobChart.resize();
  genderChart && genderChart.resize();
};

onMounted(async () => {
  await initJobChart();
  await initGenderChart();
  window.addEventListener('resize', handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize);
  jobChart && jobChart.dispose();
  genderChart && genderChart.dispose();
});

//学员学历分布 - 柱状图
const initJobChart = async () => {
  const result = await getEmpJobDataApi();
  if (!result.code) return;

  jobChart = echarts.init(jobChartRef.value);
  jobChart.setOption({
    title: { text: '学员学历分布统计', left: 'center', textStyle: { fontSize: 16 } },
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 30, top: 60, bottom: 40 },
    xAxis: {
      type: 'category',
      data: result.data.jobList,
      axisLabel: { interval: 0 }
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '人数',
        type: 'bar',
        data: result.data.dataList,
        barWidth: '45%',
        itemStyle: { color: '#409EFF', borderRadius: [4, 4, 0, 0] },
        label: { show: true, position: 'top' }
      }
    ]
  });
};

//学员性别人数 - 饼图
const initGenderChart = async () => {
  const result = await getEmpGenderDataApi();
  if (!result.code) return;

  genderChart = echarts.init(genderChartRef.value);
  genderChart.setOption({
    title: { text: '学员性别统计', left: 'center', textStyle: { fontSize: 16 } },
    tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        name: '性别',
        type: 'pie',
        radius: ['35%', '60%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}: {c}人' },
        data: result.data.map(item => ({ name: item.name, value: item.value }))
      }
    ]
  });
};
</script>

<template>
  <h1>学员信息统计</h1>

  <el-row :gutter="20">
    <el-col :span="14">
      <div ref="jobChartRef" class="chart"></div>
    </el-col>
    <el-col :span="10">
      <div ref="genderChartRef" class="chart"></div>
    </el-col>
  </el-row>
</template>

<style scoped>
.chart {
  width: 100%;
  height: 480px;
  background-color: #fff;
}
</style>
