import js from '@eslint/js'
import boundaries from 'eslint-plugin-boundaries'
import reactHooks from 'eslint-plugin-react-hooks'
import globals from 'globals'
import tseslint from 'typescript-eslint'

// Chiều phụ thuộc: app → pages → features → shared
const allow = (from, to) => ({
  from: { element: { type: from } },
  allow: { to: { element: { types: to } } },
})

const publicFeatureApi = (from) => ({
  from: { element: { types: from } },
  allow: { to: { element: { type: 'feature', fileInternalPath: 'index.ts' } } },
})

export default tseslint.config(
  { ignores: ['dist', 'coverage'] },
  js.configs.recommended,
  ...tseslint.configs.recommended,
  {
    files: ['src/**/*.{ts,tsx}'],
    languageOptions: { globals: globals.browser },
    plugins: { boundaries, 'react-hooks': reactHooks },
    settings: {
      'import/resolver': { typescript: { project: './tsconfig.app.json' } },
      'boundaries/elements': [
        { type: 'app', pattern: 'src/app' },
        { type: 'pages', pattern: 'src/pages' },
        { type: 'feature', pattern: 'src/features/*', capture: ['name'] },
        { type: 'shared', pattern: 'src/shared' },
      ],
    },
    rules: {
      ...reactHooks.configs.recommended.rules,
      '@typescript-eslint/no-explicit-any': 'error',
      'boundaries/dependencies': [
        'error',
        {
          default: 'disallow',
          policies: [
            allow('app', ['app', 'pages', 'shared']),
            allow('pages', ['pages', 'shared']),
            // app và pages chỉ thấy cửa công khai của feature, dù viết đường dẫn kiểu nào
            publicFeatureApi(['app', 'pages']),
            // feature không import feature khác; trong cùng feature được phép mặc định
            allow('feature', ['shared']),
            allow('shared', ['shared']),
          ],
        },
      ],
    },
  },
)
