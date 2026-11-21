package net.chrisrichardson.ftgo.accountingservice.web;

import io.eventuate.EntityNotFoundException;
import io.eventuate.EntityWithMetadata;
import io.eventuate.sync.AggregateRepository;
import net.chrisrichardson.ftgo.accountingservice.domain.Account;
import net.chrisrichardson.ftgo.accountingservice.domain.AccountCommand;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AccountsControllerTest {

  private AggregateRepository<Account, AccountCommand> accountRepository;
  private MockMvc mockMvc;

  @Before
  @SuppressWarnings("unchecked")
  public void setUp() {
    accountRepository = mock(AggregateRepository.class);
    AccountsController controller = new AccountsController();
    ReflectionTestUtils.setField(controller, "accountRepository", accountRepository);
    mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
  }

  @Test
  public void shouldGetExistingAccount() throws Exception {
    when(accountRepository.find("account-1")).thenReturn(mock(EntityWithMetadata.class));

    mockMvc.perform(get("/accounts/account-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accountId").value("account-1"));
  }

  @Test
  public void shouldReturnNotFoundForUnknownAccount() throws Exception {
    when(accountRepository.find("missing")).thenThrow(new EntityNotFoundException());

    mockMvc.perform(get("/accounts/missing"))
            .andExpect(status().isNotFound());
  }
}
