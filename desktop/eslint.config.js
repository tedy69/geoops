import tseslint from 'typescript-eslint';

export default [
  { ignores: ['dist/**', 'src-tauri/**', 'test-results/**', 'playwright-report/**'] },
  ...tseslint.configs.recommended,
  { linterOptions: { reportUnusedDisableDirectives: 'error' } },
];
