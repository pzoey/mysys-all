package org.dromara.metabiz.schema;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.stereotype.Service;
/**
 * Schema/DDL 执行预留。一期禁止自动改表。
 */
@Service
public class MetaSchemaService {
  public void executeDdl(String ddl) {
    throw new ServiceException("一期未开放自动 DDL 执行");
  }
}
