// @ts-check
import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';

const site = 'https://ctrimble.github.io';
const base = '/combinatorics';

// Link previews. Starlight already writes each page's og:title, og:description,
// og:url, canonical link and a summary_large_image card; these add the picture.
// Redraw the image with `npm run share-image` in site/.
const shareImage = `${site}${base}/og.png`;
const shareImageAlt =
  'Java Combinatorics: combinations and permutations for Java, beside a list of permutations of 1 to 4 in Steinhaus–Johnson–Trotter order.';

export default defineConfig({
  site,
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
      head: [
        { tag: 'link', attrs: { rel: 'apple-touch-icon', href: `${base}/apple-touch-icon.png` } },
        { tag: 'meta', attrs: { property: 'og:image', content: shareImage } },
        { tag: 'meta', attrs: { property: 'og:image:type', content: 'image/png' } },
        { tag: 'meta', attrs: { property: 'og:image:width', content: '1200' } },
        { tag: 'meta', attrs: { property: 'og:image:height', content: '630' } },
        { tag: 'meta', attrs: { property: 'og:image:alt', content: shareImageAlt } },
        { tag: 'meta', attrs: { name: 'twitter:image', content: shareImage } },
        { tag: 'meta', attrs: { name: 'twitter:image:alt', content: shareImageAlt } },
      ],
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
