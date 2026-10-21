package com.cw.hx.account;

import com.cw.hx.mapper.AccountMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class AccountService {
 private final AccountMapper mapper;
 private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 public AccountService(AccountMapper mapper) { this.mapper=mapper; }
 private void ensure(long uid) { mapper.ensureProfile(uid); }
 public long version(long uid) { Long value=mapper.findTokenVersion(uid); return value==null?0:value; }
 public Map<String,Object> profile(long uid) {
  ensure(uid);
  var result=mapper.findProfile(uid);
  long avatar=((Number)result.remove("avatarVersion")).longValue();
  result.put("avatarUrl",avatar==0?"":"/api/account/avatars/"+uid+"?v="+avatar);
  result.put("followingCount",mapper.countFollows(uid));
  result.put("likesCount",mapper.countLikes(uid));
  result.put("commentsCount",mapper.countComments(uid));
  return result;
 }
 public Map<String,Object> update(long uid,String nickname,String bio) {
  nickname=nickname==null?"":nickname.trim(); bio=bio==null?"":bio.trim();
  if(nickname.isBlank() || nickname.length()>32 || bio.length()>200) throw new IllegalArgumentException("昵称为1～32字，简介最多200字");
  ensure(uid);mapper.updateProfile(uid,nickname,bio);
  return profile(uid);
 }
 @Transactional public void password(long uid,String oldPassword,String newPassword) {
  if(newPassword==null || newPassword.length()<8 || newPassword.length()>64 || newPassword.isBlank() || newPassword.getBytes(StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException("新密码须为8～64位，UTF-8长度不超过72字节");
  String hash=mapper.findPasswordForUpdate(uid);
  if(oldPassword==null || !encoder.matches(oldPassword,hash)) throw new IllegalArgumentException("当前密码不正确");
  if(encoder.matches(newPassword,hash)) throw new IllegalArgumentException("新密码不能与当前密码相同");
  ensure(uid); mapper.updatePassword(uid,encoder.encode(newPassword));
  mapper.incrementTokenVersion(uid);
 }
 public Map<String,Object> avatar(long uid,MultipartFile file) throws IOException {
  if(file==null || file.isEmpty() || file.getSize()>2*1024*1024) throw new IllegalArgumentException("请选择不超过2MB的PNG或JPEG图片");
  BufferedImage source;
  try(var stream=ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))) {
   var readers=ImageIO.getImageReaders(stream);
   if(!readers.hasNext()) throw new IllegalArgumentException("无法识别图片，请上传PNG或JPEG");
   var reader=readers.next();
   try {
    String format=reader.getFormatName();
    if(!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg")) throw new IllegalArgumentException("仅支持PNG或JPEG");
    reader.setInput(stream); int w=reader.getWidth(0),h=reader.getHeight(0);
    if(w<1 || h<1 || w>4096 || h>4096 || (long)w*h>16000000) throw new IllegalArgumentException("图片尺寸过大，最长边不超过4096像素");
    source=reader.read(0);
   } finally { reader.dispose(); }
  } catch (javax.imageio.IIOException e) { throw new IllegalArgumentException("图片已损坏，请重新选择"); }
  int side=Math.min(source.getWidth(),source.getHeight());
  int size=Math.min(side,512);
  BufferedImage output=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
  var g=output.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
  int x=(source.getWidth()-side)/2,y=(source.getHeight()-side)/2;
  g.drawImage(source,0,0,size,size,x,y,x+side,y+side,null);g.dispose();
  var bytes=new ByteArrayOutputStream();ImageIO.write(output,"png",bytes);
  ensure(uid);mapper.updateAvatar(uid,bytes.toByteArray());
  return profile(uid);
 }
 public byte[] avatarBytes(long uid) {
  var row=mapper.findAvatar(uid);
  if(row==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"暂无头像");
  return (byte[])row.get("avatar");
 }
 public java.util.List<Map<String,Object>> recentComments(long uid) { return mapper.findRecentComments(uid); }
}
