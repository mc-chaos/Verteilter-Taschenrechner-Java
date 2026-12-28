// Commitlint configuration for .github/workflows/commitlint.yml.
//
// The type list mirrors docs/workflow.md section 2. It extends
// @commitlint/config-conventional, whose default type-enum does not know the
// project type `bump`.
export default {
  extends: ['@commitlint/config-conventional'],
  rules: {
    'type-enum': [
      2,
      'always',
      [
        'build',
        'bump',
        'chore',
        'ci',
        'docs',
        'feat',
        'fix',
        'perf',
        'refactor',
        'revert',
        'style',
        'test',
      ],
    ],
  },
  // Dependabot-generated commit bodies contain release-note lines longer than
  // the body-max-line-length limit and cannot be edited by the project. Skip
  // only those bot commits; all project commits stay checked.
  ignores: [(commit) => commit.includes('Signed-off-by: dependabot[bot]')],
};
