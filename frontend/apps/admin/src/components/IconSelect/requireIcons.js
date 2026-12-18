const iconModules = import.meta.glob('../../assets/icons/svg/*.svg', {
  eager: true,
  query: '?raw',
  import: 'default'
})

const icons = Object.keys(iconModules)
  .map(filePath => filePath.split('/').pop()?.replace(/\.svg$/, '') || '')
  .filter(Boolean)
  .sort()

export default icons