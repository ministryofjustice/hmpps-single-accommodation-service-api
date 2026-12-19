# FAMA setup

Some notes on how the documentation project was setup

## Initial Setup

first install ruby via brew to get a version newer than mac default

```
brew install ruby
echo 'export PATH="/opt/homebrew/opt/ruby/bin:$PATH"' >> ~/.zshrc
source ~/.zshrc
hash -r
which ruby
which gem
```

then followed https://middlemanapp.com/basics/install/ to get middleman installed

then followed https://alphagov.github.io/tech-docs-gem/create_project/get_started/#install-tech-docs-template-dependencies to init the docs

```
middleman init tech-docs -T alphagov/tech-docs-template
cd tech-docs
bundle install
```

i then ran the site but the CSS wasn't working

spotted a stack trace in the startup logs. after checking with copilot, pinned sass to 1.x

can then run the site locally using

```
bundle exec middleman server --watcher-force-polling
```

## Publish on merge

[hmpps-interventions-docs](https://github.com/ministryofjustice/hmpps-interventions-docs) was used a guide for publishing via workflows