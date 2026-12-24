package io.ivyteam.devops.pullrequest;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.user.UserRepository;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.View;

@Route("/pulls")
public class PullRequestsView extends View implements BeforeEnterObserver {

  private final PullRequestRepository prs;
  private final UserRepository users;

  public PullRequestsView(PullRequestRepository prs, UserRepository users) {
    this.prs = prs;
    this.users = users;
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    var userCache = new UserCache(users.all());
    setContent(new PullRequestGrid(prs.all(), userCache, new UrlState(event.getLocation())).create());
  }

  @Override
  public String title() {
    return "Pull Requests";
  }
}
