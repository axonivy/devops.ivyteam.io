package io.ivyteam.devops.user;

import org.springframework.beans.factory.annotation.Autowired;

import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.branch.BranchGrid;
import io.ivyteam.devops.branch.BranchRepository;
import io.ivyteam.devops.pullrequest.PullRequestCache;
import io.ivyteam.devops.pullrequest.PullRequestGrid;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.UrlTabs;
import io.ivyteam.devops.view.View;

@Route("/users")
public class UserView extends View implements HasUrlParameter<String> {

  @Autowired
  BranchRepository branches;

  @Autowired
  PullRequestRepository pullRequests;

  @Autowired
  private UserRepository users;

  @Override
  public void setParameter(BeforeEvent event, String user) {
    title.setText(user);
    setTitleExtras(Ui.gitHubLink(User.ghLink(user)));

    var url = new UrlState(event.getLocation());
    var userCache = new UserCache(users.all());
    var userPrs = pullRequests.findByUser(user);
    var userBranches = branches.findByUser(user);

    var tabs = new UrlTabs(url);
    tabs.addTab("pulls", "Pull Requests", userPrs.size(),
        new PullRequestGrid(userPrs, userCache, url).withoutAuthor().create());
    tabs.addTab("branches", "Branches", userBranches.size(),
        new BranchGrid(userBranches, new PullRequestCache(pullRequests.all()), userCache, url).withoutAuthor()
            .create());
    setContent(tabs.restoreSelection());
  }
}
