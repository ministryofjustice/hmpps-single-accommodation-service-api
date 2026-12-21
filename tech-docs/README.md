# Technical Documentation

This project uses the [Tech Docs Template][template], which is a [Middleman template][mmt] that you can use to build technical documentation using a GOV.UK style.

The project was initialised using the instructions provided by the [Tech Docs Template][template], utilising middleman. See [FAMA Setup Notes](FAMA-SETUP-NOTES.md) for how this was applied for FAMA

👉 To find out more about setting up and managing content for a website using this template, see the [Tech Docs Template documentation][tdt-docs].

## Before you start

To use the Tech Docs Template you need:

- [Ruby][install-ruby]
- [Middleman][install-middleman]

On a Mac, you can install as follows

```
brew install ruby
echo 'export PATH="/opt/homebrew/opt/ruby/bin:$PATH"' >> ~/.zshrc
source ~/.zshrc
hash -r
which ruby
which gem
```

then

```
gem install middleman
```

## Making changes

To make changes to the documentation for the Tech Docs Template website, edit files in the `source` folder of this repository.

You can add content by editing the `.html.md.erb` files. These files support content in:

- Markdown
- HTML
- Ruby

👉 You can use Markdown and HTML to [generate different content types][example-content] and [Ruby partials to manage content][partials].

👉 Learn more about [producing more complex page structures][multipage] for your website.

Mermaid diagrams can be written in fenced `mermaid` code blocks. Mermaid is loaded
from jsDelivr on template pages; the diagram source remains visible if JavaScript
or the CDN is unavailable.

## Preview your changes locally

To preview your new website locally, use the 'build-locally.sh' script

👉 See the generated website on `http://localhost:4567` in your browser. Any content changes you make to your website will be updated in real time.

To shut down the Middleman instance running on your machine, use `ctrl+C`.

If you make changes to the `config/tech-docs.yml` configuration file, you need to restart Middleman to see the changes.

## Build

To build the HTML pages from content in your `source` folder, run:

```
bundle exec middleman build
```

Every time you run this command, the `build` folder gets generated from scratch. This means any changes to the `build` folder that are not part of the build command will get overwritten.

You shouldn't need to do this unless debugging because the changes are automatically built and deployed to the github site on merge to main

The Pages workflow builds from `tech-docs/` using the checked-in Gemfile,
lockfile and Middleman configuration, then publishes `tech-docs/build`. It can
also be run manually from GitHub Actions.

## Troubleshooting

Run `bundle update` to make sure you're using the most recent Ruby gem versions.

Run `bundle exec middleman build --verbose` to get detailed error messages to help with finding the problem.

## Licence

Unless stated otherwise, the codebase is released under [the MIT License][mit].
This covers both the codebase and any sample code in the documentation.

The documentation is [© Crown copyright][copyright] and available under the terms of the [Open Government 3.0][ogl] licence.

[mit]: LICENCE
[copyright]: http://www.nationalarchives.gov.uk/information-management/re-using-public-sector-information/uk-government-licensing-framework/crown-copyright/
[ogl]: http://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/
[mmt]: https://middlemanapp.com/advanced/project_templates/
[tdt-docs]: https://alphagov.github.io/tech-docs-gem/
[config]: https://alphagov.github.io/tech-docs-gem//configuration-options.html#configuration-options
[frontmatter]: https://alphagov.github.io/tech-docs-gem//frontmatter.html#frontmatter
[multipage]: https://alphagov.github.io/tech-docs-gem//multipage.html#build-a-multipage-site
[example-content]: https://alphagov.github.io/tech-docs-gem//content.html#content-examples
[partials]: https://alphagov.github.io/tech-docs-gem//single_page.html#add-partial-lines
[install-ruby]: https://alphagov.github.io/tech-docs-gem//create_project/get_started/#install-ruby
[install-middleman]: https://alphagov.github.io/tech-docs-gem//create_project/get_started/#install-middleman
[gem]: https://github.com/alphagov/tech-docs-gem
[template]: https://github.com/alphagov/tech-docs-template
