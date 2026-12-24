package io.ivyteam.devops.settings;

import java.util.List;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.formlayout.FormLayout.ResponsiveStep;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.textfield.TextFieldBase;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.View;

@Route("/settings")
public class SettingsView extends View {

  private final PasswordField gitHubClientId = new PasswordField("Client ID");
  private final PasswordField gitHubClientSecret = new PasswordField("Client secret");
  private final TextField gitHubAppId = new TextField("Application ID");
  private final TextField gitHubAppInstallationId = new TextField("Installation ID");
  private final TextField excludedBranchPrefixes = new TextField("Excluded branch prefixes");
  private final TextField branchProtectionPrefixes = new TextField("Protected branch prefixes");
  private final TextField autolinkPrefix = new TextField("Prefix");
  private final TextField autolinkUrl = new TextField("URL");

  private final Button save = new Button("Save");
  private final Button discard = new Button("Discard changes");

  public SettingsView() {
    excludedBranchPrefixes.setHelperText("Hidden by default in branch lists, e.g. main,release/,stale/");
    branchProtectionPrefixes.setHelperText("Protection is turned on for these branches, and off for all others");
    autolinkPrefix.setHelperText("e.g. XIVY-");
    autolinkUrl.setHelperText("Use <num> as placeholder, e.g. https://example.com/browse/XIVY-<num>");

    for (var field : List.<TextFieldBase<?, String>>of(gitHubClientId, gitHubClientSecret, gitHubAppId,
        gitHubAppInstallationId, excludedBranchPrefixes, branchProtectionPrefixes, autolinkPrefix, autolinkUrl)) {
      field.setValueChangeMode(ValueChangeMode.EAGER);
      field.addValueChangeListener(this::changed);
    }

    save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    save.addClickListener(_ -> save());
    discard.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    discard.addClickListener(_ -> load());

    var actions = Ui.div("form-actions", save, discard);
    actions.addClassName("sticky");

    var page = Ui.page(
        Ui.card("GitHub login", "Used to log in to this website. Changes take effect after a restart.",
            form(gitHubClientId, gitHubClientSecret)),
        Ui.card("GitHub app", "Used to read and update the repositories of the organization.",
            form(gitHubAppId, gitHubAppInstallationId)),
        Ui.card("Branches", "Comma separated lists of branch name prefixes.",
            form(excludedBranchPrefixes, branchProtectionPrefixes)),
        Ui.card("Autolinks", "Turns references like XIVY-123 into links on GitHub.",
            form(autolinkPrefix, autolinkUrl)),
        actions);
    page.addClassName("narrow");
    setContent(page);

    load();
  }

  private static FormLayout form(Component... fields) {
    var form = new FormLayout(fields);
    form.setResponsiveSteps(new ResponsiveStep("0", 1));
    return form;
  }

  private void changed(AbstractField.ComponentValueChangeEvent<?, String> event) {
    if (event.isFromClient()) {
      setDirty(true);
    }
  }

  private void setDirty(boolean dirty) {
    save.setEnabled(dirty);
    discard.setEnabled(dirty);
  }

  private void load() {
    var settings = SettingsManager.INSTANCE.get();
    gitHubClientId.setValue(settings.gitHubClientId());
    gitHubClientSecret.setValue(settings.gitHubClientSecret());
    gitHubAppId.setValue(settings.gitHubAppId());
    gitHubAppInstallationId.setValue(settings.gitHubAppInstallationId());
    excludedBranchPrefixes.setValue(settings.excludedBranchPrefixes());
    branchProtectionPrefixes.setValue(settings.branchProtectionPrefixes());
    autolinkPrefix.setValue(settings.autolinkPrefix());
    autolinkUrl.setValue(settings.autolinkUrl());
    setDirty(false);
  }

  private void save() {
    var settings = SettingsManager.INSTANCE.get();
    settings.gitHubClientId(gitHubClientId.getValue());
    settings.gitHubClientSecret(gitHubClientSecret.getValue());
    settings.gitHubAppId(gitHubAppId.getValue());
    settings.gitHubAppInstallationId(gitHubAppInstallationId.getValue());
    settings.excludedBranchPrefixes(excludedBranchPrefixes.getValue());
    settings.branchProtectionPrefixes(branchProtectionPrefixes.getValue());
    settings.autolinkPrefix(autolinkPrefix.getValue());
    settings.autolinkUrl(autolinkUrl.getValue());
    SettingsManager.INSTANCE.save(settings);
    setDirty(false);
    Ui.success("Settings saved");
  }

  @Override
  public String title() {
    return "Settings";
  }
}
