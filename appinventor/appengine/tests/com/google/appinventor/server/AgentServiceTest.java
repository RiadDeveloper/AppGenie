// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server;

import static org.mockito.Mockito.when;

import com.google.appinventor.common.testutils.TestUtils;
import com.google.appinventor.server.agent.AgentServiceImpl;
import com.google.appinventor.server.agent.MockLlmProvider;
import com.google.appinventor.server.encryption.KeyczarEncryptor;
import com.google.appinventor.server.storage.StorageIo;
import com.google.appinventor.server.storage.StorageIoInstanceHolder;
import com.google.appinventor.shared.rpc.agent.AgentChatMessage;
import com.google.appinventor.shared.rpc.agent.AgentReply;
import com.google.appinventor.shared.rpc.project.youngandroid.NewYoungAndroidProjectParameters;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;
import com.google.appinventor.shared.rpc.user.User;
import com.google.appinventor.shared.storage.StorageUtil;

import static junit.framework.Assert.assertEquals;
import static junit.framework.Assert.assertNotNull;
import static junit.framework.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

/**
 * End-to-end tests for {@link AgentServiceImpl} with the {@link MockLlmProvider}:
 * tools, plan validation, apply, and chat-history persistence, against the
 * real component catalogue and the local datastore. No API key or network.
 *
 * <p>Lives in this package (like {@link ProjectServiceTest}) so the
 * protected {@code setUp()}/{@code tearDown()} of {@link LocalDatastoreTestCase}
 * are accessible.
 */
public class AgentServiceTest {
  private final LocalDatastoreTestCase helper = LocalDatastoreTestCase.createHelper();

  private static final String USER_ID_ONE = "id1";
  private static final String USER_EMAIL_ONE = "noname1@domain.com";
  private static final String PROJECT_NAME = "AgentTest";
  private static final String PACKAGE_BASE = "com.domain.noname.";
  private static final String SESSION_ID = "test-session";

  public static final String KEYSTORE_ROOT_PATH = TestUtils.APP_INVENTOR_ROOT_DIR +
      "/appengine/build/war/";  // must end with a slash

  private StorageIo storageIo;
  private ProjectServiceImpl projectServiceImpl;
  private AgentServiceImpl agentServiceImpl;
  private long projectId;

  private LocalUser localUserMock;
  private MockedStatic<LocalUser> localUserStatic;

  @Before
  public void setUp() throws Exception {
    helper.setUp();
    storageIo = StorageIoInstanceHolder.getInstance();

    localUserMock = Mockito.mock(LocalUser.class);
    localUserStatic = Mockito.mockStatic(LocalUser.class);
    Mockito.when(localUserMock.getSessionId()).thenReturn(SESSION_ID);
    localUserStatic.when(LocalUser::getInstance).thenReturn(localUserMock);
    KeyczarEncryptor.rootPath.setForTest(KEYSTORE_ROOT_PATH);

    when(localUserMock.getUserId()).thenReturn(USER_ID_ONE);
    storageIo.getUser(USER_ID_ONE, USER_EMAIL_ONE);
    projectServiceImpl = new ProjectServiceImpl();
    localUserMock.set(new User("1", "NonSuch", false, false, null));
    localUserMock.setSessionId(SESSION_ID);

    NewYoungAndroidProjectParameters params = new NewYoungAndroidProjectParameters(
        PACKAGE_BASE + PROJECT_NAME);
    projectId = projectServiceImpl.newProject(
        YoungAndroidProjectNode.YOUNG_ANDROID_PROJECT_TYPE, PROJECT_NAME, params).getProjectId();

    agentServiceImpl = new AgentServiceImpl();
    agentServiceImpl.setProviderForTest(new MockLlmProvider());
  }

  @After
  public void tearDown() throws Exception {
    helper.tearDown();
    localUserStatic.close();
  }

  @Test
  public void testHistoryEmptyInitially() throws Exception {
    assertTrue(agentServiceImpl.getHistory(SESSION_ID, projectId).isEmpty());
  }

  @Test
  public void testIsConfiguredWithMock() throws Exception {
    assertTrue(agentServiceImpl.isConfigured(SESSION_ID));
  }

  @Test
  public void testSendMessageBuildsLoginScreen() throws Exception {
    List<String> sourceFiles = storageIo.getProjectSourceFiles(USER_ID_ONE, projectId);
    assertTrue("project source files: " + sourceFiles,
        sourceFiles.contains("src/com/domain/noname/AgentTest/Screen1.scm"));

    AgentReply reply = agentServiceImpl.sendMessage(SESSION_ID, projectId,
        "Make a login screen with username and password fields and a login button.");
    assertNotNull(reply);
    assertTrue("agent reported warnings: " + reply.warnings, reply.warnings.isEmpty());
    assertEquals("reply was: \"" + reply.reply + "\" warnings: " + reply.warnings,
        2, reply.appliedChanges.size());

    String scm = storageIo.downloadFile(USER_ID_ONE, projectId,
        "src/com/domain/noname/AgentTest/Screen1.scm", StorageUtil.DEFAULT_CHARSET);
    assertTrue("Screen1.scm has no LoginButton: " + scm, scm.contains("LoginButton"));
    assertTrue("Screen1.scm has no UsernameBox: " + scm, scm.contains("UsernameBox"));
    assertTrue("Screen1.scm has no PasswordBox: " + scm, scm.contains("PasswordBox"));
    assertTrue("Screen1.scm has no StatusLabel: " + scm, scm.contains("StatusLabel"));

    String bky = storageIo.downloadFile(USER_ID_ONE, projectId,
        "src/com/domain/noname/AgentTest/Screen1.bky", StorageUtil.DEFAULT_CHARSET);
    assertTrue("Screen1.bky has no Click event block: " + bky, bky.contains("component_event"));
    assertTrue("Screen1.bky does not reference LoginButton: " + bky, bky.contains("LoginButton"));
    assertTrue("Screen1.bky has no Welcome text: " + bky, bky.contains("Welcome!"));

    List<AgentChatMessage> history = agentServiceImpl.getHistory(SESSION_ID, projectId);
    assertEquals(2, history.size());
    assertEquals("user", history.get(0).role);
    assertEquals("agent", history.get(1).role);

    assertTrue("agent chat/conversation.json was not stored in the project",
        storageIo.getProjectSourceFiles(USER_ID_ONE, projectId)
            .contains("agent chat/conversation.json"));
    String conversation = storageIo.downloadFile(USER_ID_ONE, projectId,
        "agent chat/conversation.json", StorageUtil.DEFAULT_CHARSET);
    assertTrue("conversation does not contain the user message: " + conversation,
        conversation.contains("Make a login screen"));
  }
}
