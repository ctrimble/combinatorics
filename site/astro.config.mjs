// @ts-check
import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';

const base = '/combinatorics';

export default defineConfig({
  site: 'https://ctrimble.github.io',
  base,
  trailingSlash: 'always',
  redirects: {
    '/guides/change-events/': `${base}/guides/visitors/`,
  },
  integrations: [
    starlight({
      title: 'Java Combinatorics',
      description:
        'Combinations and permutations for Java: fast iteration, ranking and unranking, streams, and a dozen orders including Gray codes.',
      logo: { src: './src/assets/logo.svg', replacesTitle: false },
      favicon: '/favicon.svg',
      social: [
        { icon: 'github', label: 'GitHub', href: 'https://github.com/ctrimble/combinatorics' },
      ],
      editLink: { baseUrl: 'https://github.com/ctrimble/combinatorics/edit/develop/site/' },
      customCss: ['./src/styles/theme.css'],
      expressiveCode: { themes: ['github-dark-default', 'github-light-default'] },
      sidebar: [
        {
          label: 'Start here',
          items: [
            { label: 'Getting started', slug: 'getting-started' },
            { label: 'The fluent API', slug: 'guides/fluent-api' },
          ],
        },
        {
          label: 'Orders',
          items: [
            { label: 'Choosing an order', slug: 'orders' },
            { label: 'Gray code limits', slug: 'orders/gray-code-limits' },
          ],
        },
        {
          label: 'Combination orders',
          items: [{ autogenerate: { directory: 'orders/combinations' } }],
        },
        {
          label: 'Permutation orders',
          items: [{ autogenerate: { directory: 'orders/permutations' } }],
        },
        {
          label: 'Guides',
          items: [
            { label: 'Repetition', slug: 'guides/repetition' },
            { label: 'Ranking and sub-ranges', slug: 'guides/ranking' },
            { label: 'Streams', slug: 'guides/streams' },
            { label: 'Visitors', slug: 'guides/visitors' },
          ],
        },
        {
          label: 'Command line',
          items: [{ label: 'comb', slug: 'cli' }],
        },
        {
          label: 'Reference',
          items: [
            {
              label: 'Javadoc',
              link: '/apidocs/',
              attrs: { 'data-external-docs': '' },
            },
            {
              label: 'Source on GitHub',
              link: 'https://github.com/ctrimble/combinatorics',
            },
          ],
        },
      ],
    }),
  ],
});
