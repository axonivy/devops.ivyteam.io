package io.ivyteam.devops.branch;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.pullrequest.PullRequestCache;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.user.UserRepository;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.View;

@Route("branches")
public class BranchesView extends View implements BeforeEnterObserver {

  private final BranchRepository branches;
  private final PullRequestRepository prs;
  private final UserRepository users;

  public BranchesView(BranchRepository branches, PullRequestRepository prs, UserRepository users) {
    this.branches = branches;
    this.prs = prs;
    this.users = users;
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    var prCache = new PullRequestCache(prs.all());
    var userCache = new UserCache(users.all());
    setContent(new BranchGrid(branches.all(), prCache, userCache, new UrlState(event.getLocation())).create());
  }

  @Override
  public String title() {
    return "Branches";
  }
}
