package com.cw.hx.social;
import com.cw.hx.mapper.searchmapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SearchSortingIntegrationTest {
 @Autowired searchmapper mapper;
 @Autowired JdbcTemplate db;
 @Test void categoryAndSortReachSql() {
  var all=mapper.search("","","latest");
  assertFalse(all.isEmpty());
  for(int i=1;i<all.size();i++) {
   var before=all.get(i-1).getTime();var after=all.get(i).getTime();
   if(before!=null && after!=null) assertFalse(before.before(after));
  }
  var popular=mapper.search("",null,"popular");
  assertEquals(all.size(),popular.size());
  for(int i=1;i<popular.size();i++) assertTrue(popular.get(i-1).getLikes()>=popular.get(i).getLikes());
  String category=db.queryForObject("SELECT category FROM acg WHERE category IS NOT NULL AND category<>'' LIMIT 1",String.class);
  var filtered=mapper.search("",category,"popular");
  assertFalse(filtered.isEmpty());
  assertTrue(filtered.stream().allMatch(image -> category.equals(image.getCategory())));
  String title=all.stream().map(image -> image.getTitle()).filter(t -> t!=null && !t.isBlank()).findFirst().orElseThrow();
  assertEquals(title,mapper.search(title,"","relevance").get(0).getTitle());
 }
}
